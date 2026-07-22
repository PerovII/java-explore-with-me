package ru.practicum.comment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.CommentMapper;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.comment.repository.CommentSpecifications;
import ru.practicum.common.OffsetPageRequest;
import ru.practicum.event.service.EventLookupService;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentQueryServiceImpl implements CommentQueryService {
    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("createdOn"),
            Sort.Order.desc("id")
    );

    private final CommentRepository commentRepository;
    private final EventLookupService eventLookupService;

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getPublicEventComments(Long eventId, int from, int size) {
        eventLookupService.getPublishedEvent(eventId);
        return commentRepository.findAllByEventIdAndStatus(
                        eventId,
                        CommentStatus.PUBLISHED,
                        new OffsetPageRequest(from, size, NEWEST_FIRST)
                ).stream()
                .map(CommentMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getUserComments(Long userId, int from, int size) {
        eventLookupService.checkUserExists(userId);
        return commentRepository.findAllByAuthorId(
                        userId,
                        new OffsetPageRequest(from, size, NEWEST_FIRST)
                ).stream()
                .map(CommentMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getEventCommentsByOwner(Long userId, Long eventId, int from, int size) {
        eventLookupService.getUserEvent(userId, eventId);
        return commentRepository.findAllByEventId(
                        eventId,
                        new OffsetPageRequest(from, size, NEWEST_FIRST)
                ).stream()
                .map(CommentMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentDto> getCommentsByAdmin(List<CommentStatus> statuses,
                                               List<Long> authors,
                                               List<Long> events,
                                               int from,
                                               int size) {
        Specification<Comment> specification = Specification.where(CommentSpecifications.hasStatuses(statuses))
                .and(CommentSpecifications.hasAuthors(authors))
                .and(CommentSpecifications.hasEvents(events));

        return commentRepository.findAll(
                        specification,
                        new OffsetPageRequest(from, size, NEWEST_FIRST)
                ).getContent().stream()
                .map(CommentMapper::toDto)
                .toList();
    }
}
