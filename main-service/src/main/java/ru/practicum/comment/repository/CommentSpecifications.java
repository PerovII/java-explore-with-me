package ru.practicum.comment.repository;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentStatus;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class CommentSpecifications {
    public static Specification<Comment> hasStatuses(List<CommentStatus> statuses) {
        return (root, query, builder) -> statuses == null || statuses.isEmpty()
                ? builder.conjunction()
                : root.get("status").in(statuses);
    }

    public static Specification<Comment> hasAuthors(List<Long> authorIds) {
        return (root, query, builder) -> authorIds == null || authorIds.isEmpty()
                ? builder.conjunction()
                : root.get("author").get("id").in(authorIds);
    }

    public static Specification<Comment> hasEvents(List<Long> eventIds) {
        return (root, query, builder) -> eventIds == null || eventIds.isEmpty()
                ? builder.conjunction()
                : root.get("event").get("id").in(eventIds);
    }
}
