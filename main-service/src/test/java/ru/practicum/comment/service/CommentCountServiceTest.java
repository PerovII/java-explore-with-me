package ru.practicum.comment.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.comment.repository.PublishedAuthorCommentCount;
import ru.practicum.comment.repository.PublishedCommentCount;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentCountServiceTest {
    @Mock
    private CommentRepository commentRepository;

    @Mock
    private PublishedCommentCount publishedCommentCount;

    @Mock
    private PublishedAuthorCommentCount publishedAuthorCommentCount;

    @InjectMocks
    private CommentCountService commentCountService;

    @Test
    void getPublishedCommentsCountShouldReturnCountsByEventIds() {
        when(publishedCommentCount.getEventId()).thenReturn(1L);
        when(publishedCommentCount.getCommentCount()).thenReturn(2L);
        when(commentRepository.findCommentCounts(List.of(1L, 2L), CommentStatus.PUBLISHED))
                .thenReturn(List.of(publishedCommentCount));

        Map<Long, Long> actual = commentCountService.getPublishedCommentsCount(List.of(1L, 2L));

        assertEquals(Map.of(1L, 2L), actual);
        verify(commentRepository).findCommentCounts(List.of(1L, 2L), CommentStatus.PUBLISHED);
    }

    @Test
    void getPublishedCommentsCountShouldReturnZeroWhenEventHasNoComments() {
        when(commentRepository.findCommentCounts(List.of(1L), CommentStatus.PUBLISHED)).thenReturn(List.of());

        assertEquals(0L, commentCountService.getPublishedCommentsCount(1L));
    }

    @Test
    void getPublishedCommentsCountByAuthorsShouldReturnCountsByAuthorIds() {
        when(publishedAuthorCommentCount.getAuthorId()).thenReturn(1L);
        when(publishedAuthorCommentCount.getCommentCount()).thenReturn(3L);
        when(commentRepository.findCommentCountsByAuthors(List.of(1L, 2L), CommentStatus.PUBLISHED))
                .thenReturn(List.of(publishedAuthorCommentCount));

        Map<Long, Long> actual = commentCountService.getPublishedCommentsCountByAuthors(List.of(1L, 2L));

        assertEquals(Map.of(1L, 3L), actual);
        verify(commentRepository).findCommentCountsByAuthors(List.of(1L, 2L), CommentStatus.PUBLISHED);
    }
}
