package ru.practicum.user.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.user.dto.UserDto;
import ru.practicum.user.model.User;
import ru.practicum.user.repository.UserRepository;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private CommentCountService commentCountService;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void getUsersShouldReturnPublishedCommentsCount() {
        User firstUser = new User(1L, "Ivan", "ivan@mail.ru");
        User secondUser = new User(2L, "Anna", "anna@mail.ru");
        when(userRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(firstUser, secondUser)));
        when(commentCountService.getPublishedCommentsCountByAuthors(List.of(1L, 2L)))
                .thenReturn(Map.of(1L, 3L));

        List<UserDto> actual = userService.getUsers(null, 0, 10);

        assertEquals(3L, actual.get(0).getCommentsCount());
        assertEquals(0L, actual.get(1).getCommentsCount());
        verify(commentCountService).getPublishedCommentsCountByAuthors(List.of(1L, 2L));
    }
}
