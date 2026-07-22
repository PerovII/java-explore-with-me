package ru.practicum.comment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.CommentMapper;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentDeletionSource;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.event.service.EventLookupService;
import ru.practicum.exception.ConflictException;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentModerationService {
    private final CommentLookupService commentLookupService;
    private final CommentValidator commentValidator;
    private final EventLookupService eventLookupService;

    @Transactional
    public void deleteByEventOwner(Long userId, Long eventId, Long commentId) {
        eventLookupService.getUserEvent(userId, eventId);
        Comment comment = commentLookupService.getEventComment(eventId, commentId);
        if (comment.getAuthor().getId().equals(userId)) {
            throw new ConflictException("Собственный комментарий нужно удалять от имени его автора");
        }
        delete(comment, CommentDeletionSource.EVENT_OWNER);
        log.info("Комментарий удалён владельцем события: id={}, event={}, owner={}", commentId, eventId, userId);
    }

    @Transactional
    public CommentDto restoreByEventOwner(Long userId, Long eventId, Long commentId) {
        eventLookupService.getUserEvent(userId, eventId);
        Comment comment = commentLookupService.getEventComment(eventId, commentId);
        commentValidator.checkDeleted(comment);
        if (comment.getDeletedBy() != CommentDeletionSource.EVENT_OWNER) {
            throw new ConflictException("Владелец события может восстановить только удалённый им комментарий");
        }
        restore(comment);
        log.info("Комментарий восстановлен владельцем события: id={}, event={}, owner={}", commentId, eventId, userId);
        return CommentMapper.toDto(comment);
    }

    @Transactional
    public void deleteByAdmin(Long commentId) {
        Comment comment = commentLookupService.getComment(commentId);
        delete(comment, CommentDeletionSource.ADMIN);
        log.info("Комментарий удалён администратором: id={}", commentId);
    }

    @Transactional
    public CommentDto restoreByAdmin(Long commentId) {
        Comment comment = commentLookupService.getComment(commentId);
        commentValidator.checkDeleted(comment);
        if (comment.getDeletedBy() == CommentDeletionSource.AUTHOR) {
            throw new ConflictException("Комментарий, удалённый автором, восстановить нельзя");
        }
        restore(comment);
        log.info("Комментарий восстановлен администратором: id={}", commentId);
        return CommentMapper.toDto(comment);
    }

    private void delete(Comment comment, CommentDeletionSource source) {
        commentValidator.checkPublished(comment);
        comment.setStatus(CommentStatus.DELETED);
        comment.setDeletedOn(LocalDateTime.now());
        comment.setDeletedBy(source);
    }

    private void restore(Comment comment) {
        comment.setStatus(CommentStatus.PUBLISHED);
        comment.setDeletedOn(null);
        comment.setDeletedBy(null);
    }
}
