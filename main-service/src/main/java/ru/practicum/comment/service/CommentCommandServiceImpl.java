package ru.practicum.comment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.CommentMapper;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.dto.NewCommentDto;
import ru.practicum.comment.dto.UpdateCommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentDeletionSource;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.event.model.Event;
import ru.practicum.event.service.EventLookupService;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentCommandServiceImpl implements CommentCommandService {
    private final CommentRepository commentRepository;
    private final CommentLookupService commentLookupService;
    private final CommentValidator commentValidator;
    private final EventLookupService eventLookupService;

    @Override
    @Transactional
    public CommentDto addComment(Long userId, Long eventId, NewCommentDto newCommentDto) {
        User author = eventLookupService.getUser(userId);
        Event event = eventLookupService.getPublishedEvent(eventId);
        String text = commentValidator.normalizeText(newCommentDto.getText());

        Comment comment = commentRepository.save(CommentMapper.toEntity(text, author, event));
        log.info("Комментарий создан: id={}, author={}, event={}", comment.getId(), userId, eventId);
        return CommentMapper.toDto(comment);
    }

    @Override
    @Transactional
    public CommentDto updateComment(Long userId, Long commentId, UpdateCommentDto updateCommentDto) {
        eventLookupService.checkUserExists(userId);
        Comment comment = commentLookupService.getAuthorComment(userId, commentId);
        commentValidator.checkCanEdit(comment);

        comment.setText(commentValidator.normalizeText(updateCommentDto.getText()));
        comment.setUpdatedOn(LocalDateTime.now());
        log.info("Комментарий обновлён: id={}, author={}", commentId, userId);
        return CommentMapper.toDto(comment);
    }

    @Override
    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        eventLookupService.checkUserExists(userId);
        Comment comment = commentLookupService.getAuthorComment(userId, commentId);
        commentValidator.checkPublished(comment);

        comment.setStatus(CommentStatus.DELETED);
        comment.setDeletedOn(LocalDateTime.now());
        comment.setDeletedBy(CommentDeletionSource.AUTHOR);
        log.info("Комментарий удалён автором: id={}, author={}", commentId, userId);
    }
}
