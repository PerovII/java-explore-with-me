package ru.practicum.comment.service;

import org.springframework.stereotype.Component;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.exception.BadRequestException;
import ru.practicum.exception.ConflictException;

import java.time.LocalDateTime;

@Component
public class CommentValidator {
    private static final int MAX_TEXT_LENGTH = 2000;
    private static final int EDIT_PERIOD_HOURS = 1;

    public String normalizeText(String text) {
        String normalizedText = text == null ? "" : text.trim();
        if (normalizedText.isEmpty()) {
            throw new BadRequestException("Текст комментария не должен быть пустым");
        }
        if (normalizedText.length() > MAX_TEXT_LENGTH) {
            throw new BadRequestException("Текст комментария не должен быть длиннее 2000 символов");
        }
        return normalizedText;
    }

    public void checkCanEdit(Comment comment) {
        checkPublished(comment);
        if (LocalDateTime.now().isAfter(comment.getCreatedOn().plusHours(EDIT_PERIOD_HOURS))) {
            throw new ConflictException("Комментарий можно редактировать только в течение часа после создания");
        }
    }

    public void checkPublished(Comment comment) {
        if (comment.getStatus() != CommentStatus.PUBLISHED) {
            throw new ConflictException("Комментарий уже удалён");
        }
    }

    public void checkDeleted(Comment comment) {
        if (comment.getStatus() != CommentStatus.DELETED) {
            throw new ConflictException("Восстановить можно только удалённый комментарий");
        }
    }
}
