package ru.practicum.comment.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentStatus;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long>, JpaSpecificationExecutor<Comment> {
    @EntityGraph(attributePaths = "author")
    List<Comment> findAllByEventIdAndStatus(Long eventId, CommentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    List<Comment> findAllByEventId(Long eventId, Pageable pageable);

    @EntityGraph(attributePaths = "author")
    List<Comment> findAllByAuthorId(Long authorId, Pageable pageable);

    Optional<Comment> findByIdAndAuthorId(Long id, Long authorId);

    Optional<Comment> findByIdAndEventId(Long id, Long eventId);

    @Override
    @EntityGraph(attributePaths = "author")
    Page<Comment> findAll(Specification<Comment> specification, Pageable pageable);
}
