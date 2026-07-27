package ru.practicum.comment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentDeletionSource;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.event.model.Event;
import ru.practicum.event.service.EventLookupService;
import ru.practicum.exception.ConflictException;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentModerationServiceTest {
    @Mock
    private CommentLookupService commentLookupService;

    @Mock
    private EventLookupService eventLookupService;

    private CommentModerationService commentModerationService;

    @BeforeEach
    void setUp() {
        commentModerationService = new CommentModerationService(
                commentLookupService,
                new CommentValidator(),
                eventLookupService
        );
    }

    @Test
    void eventOwnerShouldDeleteAndRestoreAnotherUserComment() {
        Comment comment = makeComment(2L);
        when(commentLookupService.getEventComment(1L, 1L)).thenReturn(comment);

        commentModerationService.deleteByEventOwner(1L, 1L, 1L);
        assertAll(
                () -> assertEquals(CommentStatus.DELETED, comment.getStatus()),
                () -> assertEquals(CommentDeletionSource.EVENT_OWNER, comment.getDeletedBy())
        );

        CommentDto restored = commentModerationService.restoreByEventOwner(1L, 1L, 1L);
        assertAll(
                () -> assertEquals(CommentStatus.PUBLISHED, restored.getStatus()),
                () -> assertNull(restored.getDeletedBy()),
                () -> assertNull(restored.getDeletedOn())
        );
    }

    @Test
    void adminShouldNotRestoreCommentDeletedByAuthor() {
        Comment comment = makeComment(2L);
        comment.setStatus(CommentStatus.DELETED);
        comment.setDeletedBy(CommentDeletionSource.AUTHOR);
        comment.setDeletedOn(LocalDateTime.now());
        when(commentLookupService.getComment(1L)).thenReturn(comment);

        assertThrows(ConflictException.class, () -> commentModerationService.restoreByAdmin(1L));
    }

    @Test
    void eventOwnerShouldNotModerateOwnComment() {
        Comment comment = makeComment(1L);
        when(commentLookupService.getEventComment(1L, 1L)).thenReturn(comment);

        assertThrows(
                ConflictException.class,
                () -> commentModerationService.deleteByEventOwner(1L, 1L, 1L)
        );
    }

    private Comment makeComment(Long authorId) {
        User owner = new User(1L, "Owner", "owner@mail.ru");
        User author = new User(authorId, "Author", "author@mail.ru");
        Event event = new Event();
        event.setId(1L);
        event.setInitiator(owner);

        Comment comment = new Comment();
        comment.setId(1L);
        comment.setText("Комментарий");
        comment.setAuthor(author);
        comment.setEvent(event);
        comment.setStatus(CommentStatus.PUBLISHED);
        comment.setCreatedOn(LocalDateTime.now());
        return comment;
    }
}
