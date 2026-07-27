package ru.practicum.comment.controller;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.comment.dto.CommentDto;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.service.CommentModerationService;
import ru.practicum.comment.service.CommentQueryService;

import java.util.List;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/comments")
public class AdminCommentController {
    private final CommentQueryService commentQueryService;
    private final CommentModerationService commentModerationService;

    @GetMapping
    public List<CommentDto> getComments(
            @RequestParam(required = false) List<CommentStatus> statuses,
            @RequestParam(required = false) List<Long> authors,
            @RequestParam(required = false) List<Long> events,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Параметр from не может быть отрицательным") int from,
            @RequestParam(defaultValue = "10")
            @Positive(message = "Параметр size должен быть больше нуля") int size
    ) {
        return commentQueryService.getCommentsByAdmin(statuses, authors, events, from, size);
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable Long commentId) {
        commentModerationService.deleteByAdmin(commentId);
    }

    @PatchMapping("/{commentId}/restore")
    public CommentDto restoreComment(@PathVariable Long commentId) {
        return commentModerationService.restoreByAdmin(commentId);
    }
}
