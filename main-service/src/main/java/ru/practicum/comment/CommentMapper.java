package ru.practicum.comment;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.event.model.Event;
import ru.practicum.user.UserMapper;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CommentMapper {
    public static Comment toEntity(String text, User author, Event event) {
        Comment comment = new Comment();
        comment.setText(text);
        comment.setAuthor(author);
        comment.setEvent(event);
        comment.setStatus(CommentStatus.PUBLISHED);
        comment.setCreatedOn(LocalDateTime.now());
        return comment;
    }

    public static CommentDto toDto(Comment comment) {
        return new CommentDto(
                comment.getId(),
                comment.getText(),
                UserMapper.toShortDto(comment.getAuthor()),
                comment.getEvent().getId(),
                comment.getStatus(),
                DateTimeUtils.format(comment.getCreatedOn()),
                DateTimeUtils.format(comment.getUpdatedOn()),
                DateTimeUtils.format(comment.getDeletedOn()),
                comment.getDeletedBy()
        );
    }
}
