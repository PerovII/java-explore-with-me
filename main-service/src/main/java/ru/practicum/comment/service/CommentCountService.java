package ru.practicum.comment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.comment.repository.PublishedAuthorCommentCount;
import ru.practicum.comment.repository.PublishedCommentCount;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentCountService {
    private final CommentRepository commentRepository;

    @Transactional(readOnly = true)
    public Map<Long, Long> getPublishedCommentsCount(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Map.of();
        }
        return commentRepository.findCommentCounts(eventIds, CommentStatus.PUBLISHED)
                .stream()
                .collect(Collectors.toMap(
                        PublishedCommentCount::getEventId,
                        PublishedCommentCount::getCommentCount
                ));
    }

    @Transactional(readOnly = true)
    public Long getPublishedCommentsCount(Long eventId) {
        return getPublishedCommentsCount(List.of(eventId)).getOrDefault(eventId, 0L);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> getPublishedCommentsCountByAuthors(Collection<Long> authorIds) {
        if (authorIds == null || authorIds.isEmpty()) {
            return Map.of();
        }
        return commentRepository.findCommentCountsByAuthors(authorIds, CommentStatus.PUBLISHED)
                .stream()
                .collect(Collectors.toMap(
                        PublishedAuthorCommentCount::getAuthorId,
                        PublishedAuthorCommentCount::getCommentCount
                ));
    }
}
