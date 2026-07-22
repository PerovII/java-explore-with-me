package ru.practicum.comment.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.dto.NewCommentDto;
import ru.practicum.comment.dto.UpdateCommentDto;
import ru.practicum.comment.service.CommentCommandService;
import ru.practicum.comment.service.CommentModerationService;
import ru.practicum.comment.service.CommentQueryService;

import java.util.List;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/users/{userId}")
public class PrivateCommentController {
    private final CommentCommandService commentCommandService;
    private final CommentQueryService commentQueryService;
    private final CommentModerationService commentModerationService;

    @PostMapping("/events/{eventId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto addComment(@PathVariable Long userId,
                                 @PathVariable Long eventId,
                                 @Valid @RequestBody NewCommentDto newCommentDto) {
        return commentCommandService.addComment(userId, eventId, newCommentDto);
    }

    @PatchMapping("/comments/{commentId}")
    public CommentDto updateComment(@PathVariable Long userId,
                                    @PathVariable Long commentId,
                                    @Valid @RequestBody UpdateCommentDto updateCommentDto) {
        return commentCommandService.updateComment(userId, commentId, updateCommentDto);
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable Long userId, @PathVariable Long commentId) {
        commentCommandService.deleteComment(userId, commentId);
    }

    @GetMapping("/comments")
    public List<CommentDto> getUserComments(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Параметр from не может быть отрицательным") int from,
            @RequestParam(defaultValue = "10")
            @Positive(message = "Параметр size должен быть больше нуля") int size
    ) {
        return commentQueryService.getUserComments(userId, from, size);
    }

    @GetMapping("/events/{eventId}/comments")
    public List<CommentDto> getEventCommentsByOwner(
            @PathVariable Long userId,
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Параметр from не может быть отрицательным") int from,
            @RequestParam(defaultValue = "10")
            @Positive(message = "Параметр size должен быть больше нуля") int size
    ) {
        return commentQueryService.getEventCommentsByOwner(userId, eventId, from, size);
    }

    @DeleteMapping("/events/{eventId}/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCommentByEventOwner(@PathVariable Long userId,
                                          @PathVariable Long eventId,
                                          @PathVariable Long commentId) {
        commentModerationService.deleteByEventOwner(userId, eventId, commentId);
    }

    @PatchMapping("/events/{eventId}/comments/{commentId}/restore")
    public CommentDto restoreCommentByEventOwner(@PathVariable Long userId,
                                                 @PathVariable Long eventId,
                                                 @PathVariable Long commentId) {
        return commentModerationService.restoreByEventOwner(userId, eventId, commentId);
    }
}
