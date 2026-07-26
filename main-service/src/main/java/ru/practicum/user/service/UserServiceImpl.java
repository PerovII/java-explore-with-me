package ru.practicum.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.common.OffsetPageRequest;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.user.UserMapper;
import ru.practicum.user.dto.NewUserRequest;
import ru.practicum.user.dto.UserDto;
import ru.practicum.user.model.User;
import ru.practicum.user.repository.UserRepository;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final CommentCountService commentCountService;

    @Override
    @Transactional
    public UserDto addUser(NewUserRequest newUserRequest) {
        if (userRepository.existsByEmail(newUserRequest.getEmail())) {
            throw new ConflictException("Пользователь с таким email уже существует");
        }

        User user = userRepository.save(UserMapper.toEntity(newUserRequest));
        log.info("Пользователь создан: id={}, email={}", user.getId(), user.getEmail());
        return UserMapper.toDto(user, 0L);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> getUsers(List<Long> ids, int from, int size) {
        OffsetPageRequest page = new OffsetPageRequest(from, size, Sort.by("id").ascending());
        List<User> users = ids == null || ids.isEmpty()
                ? userRepository.findAll(page).getContent()
                : userRepository.findAllByIdIn(ids, page);
        Map<Long, Long> commentsCount = commentCountService.getPublishedCommentsCountByAuthors(users.stream()
                .map(User::getId)
                .toList());
        return users.stream()
                .map(user -> UserMapper.toDto(user, commentsCount.getOrDefault(user.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional
    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("Пользователь с id=" + userId + " не найден");
        }
        try {
            userRepository.deleteById(userId);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Нельзя удалить пользователя, связанного с событиями или заявками");
        }
        log.info("Пользователь удален: id={}", userId);
    }
}
