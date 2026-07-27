package ru.practicum.comment.service;

import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.model.CommentStatus;

import java.util.List;

public interface CommentQueryService {
    List<CommentDto> getPublicEventComments(Long eventId, int from, int size);

    List<CommentDto> getUserComments(Long userId, int from, int size);

    List<CommentDto> getEventCommentsByOwner(Long userId, Long eventId, int from, int size);

    List<CommentDto> getCommentsByAdmin(List<CommentStatus> statuses,
                                        List<Long> authors,
                                        List<Long> events,
                                        int from,
                                        int size);
}
