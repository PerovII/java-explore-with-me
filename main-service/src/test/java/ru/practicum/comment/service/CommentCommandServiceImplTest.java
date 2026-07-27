package ru.practicum.comment.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.dto.NewCommentDto;
import ru.practicum.comment.dto.UpdateCommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentDeletionSource;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.service.EventLookupService;
import ru.practicum.exception.ConflictException;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentCommandServiceImplTest {
    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CommentLookupService commentLookupService;

    @Spy
    private CommentValidator commentValidator;

    @Mock
    private EventLookupService eventLookupService;

    @InjectMocks
    private CommentCommandServiceImpl commentCommandService;

    @Test
    void addCommentShouldTrimTextAndPublishComment() {
        User user = new User(1L, "Ivan", "ivan@mail.ru");
        Event event = makeEvent(user);
        when(eventLookupService.getUser(1L)).thenReturn(user);
        when(eventLookupService.getPublishedEvent(1L)).thenReturn(event);
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> {
            Comment comment = invocation.getArgument(0);
            comment.setId(1L);
            return comment;
        });

        CommentDto actual = commentCommandService.addComment(1L, 1L, new NewCommentDto("  Отличное событие  "));

        assertAll(
                () -> assertEquals(1L, actual.getId()),
                () -> assertEquals("Отличное событие", actual.getText()),
                () -> assertEquals(CommentStatus.PUBLISHED, actual.getStatus()),
                () -> assertNotNull(actual.getCreatedOn())
        );
    }

    @Test
    void updateCommentShouldThrowWhenOneHourHasPassed() {
        Comment comment = makeComment();
        comment.setCreatedOn(LocalDateTime.now().minusHours(1).minusMinutes(1));
        when(commentLookupService.getAuthorComment(1L, 1L)).thenReturn(comment);

        assertThrows(
                ConflictException.class,
                () -> commentCommandService.updateComment(1L, 1L, new UpdateCommentDto("Новый текст"))
        );
    }

    @Test
    void deleteCommentShouldKeepTextAndSetAuthorAsDeletionSource() {
        Comment comment = makeComment();
        when(commentLookupService.getAuthorComment(1L, 1L)).thenReturn(comment);

        commentCommandService.deleteComment(1L, 1L);

        assertAll(
                () -> assertEquals(CommentStatus.DELETED, comment.getStatus()),
                () -> assertEquals(CommentDeletionSource.AUTHOR, comment.getDeletedBy()),
                () -> assertEquals("Комментарий", comment.getText()),
                () -> assertNotNull(comment.getDeletedOn())
        );
    }

    private Comment makeComment() {
        User user = new User(1L, "Ivan", "ivan@mail.ru");
        Comment comment = new Comment();
        comment.setId(1L);
        comment.setText("Комментарий");
        comment.setAuthor(user);
        comment.setEvent(makeEvent(user));
        comment.setStatus(CommentStatus.PUBLISHED);
        comment.setCreatedOn(LocalDateTime.now());
        return comment;
    }

    private Event makeEvent(User initiator) {
        Event event = new Event();
        event.setId(1L);
        event.setInitiator(initiator);
        event.setState(EventState.PUBLISHED);
        return event;
    }
}
