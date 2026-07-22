package ru.practicum.comment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.exception.NotFoundException;

@Component
@RequiredArgsConstructor
public class CommentLookupService {
    private final CommentRepository commentRepository;

    public Comment getComment(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException("Комментарий с id=" + commentId + " не найден"));
    }

    public Comment getAuthorComment(Long userId, Long commentId) {
        return commentRepository.findByIdAndAuthorId(commentId, userId)
                .orElseThrow(() -> new NotFoundException(
                        "Комментарий с id=" + commentId + " у пользователя с id=" + userId + " не найден"
                ));
    }

    public Comment getEventComment(Long eventId, Long commentId) {
        return commentRepository.findByIdAndEventId(commentId, eventId)
                .orElseThrow(() -> new NotFoundException(
                        "Комментарий с id=" + commentId + " у события с id=" + eventId + " не найден"
                ));
    }
}
