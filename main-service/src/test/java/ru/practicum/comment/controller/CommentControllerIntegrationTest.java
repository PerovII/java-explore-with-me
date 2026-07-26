package ru.practicum.comment.controller;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.category.model.Category;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentDeletionSource;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CommentControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CommentCountService commentCountService;

    private User eventOwner;
    private User commentAuthor;
    private Event event;

    @BeforeEach
    void setUp() {
        eventOwner = new User(null, "Owner", "owner@mail.ru");
        commentAuthor = new User(null, "Author", "author@mail.ru");
        Category category = new Category(null, "Concerts");

        entityManager.persist(eventOwner);
        entityManager.persist(commentAuthor);
        entityManager.persist(category);

        event = makePublishedEvent(eventOwner, category);
        entityManager.persist(event);
        entityManager.flush();
    }

    @Test
    void authorShouldCreateUpdateAndSoftDeleteComment() throws Exception {
        mockMvc.perform(post("/users/{userId}/events/{eventId}/comments", commentAuthor.getId(), event.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"  Первый комментарий  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.text").value("Первый комментарий"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        assertEquals(1L, commentCountService.getPublishedCommentsCount(event.getId()));
        assertEquals(
                Map.of(commentAuthor.getId(), 1L),
                commentCountService.getPublishedCommentsCountByAuthors(List.of(commentAuthor.getId()))
        );

        Comment comment = findFirstComment();
        mockMvc.perform(patch("/users/{userId}/comments/{commentId}", commentAuthor.getId(), comment.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Обновлённый комментарий\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Обновлённый комментарий"));

        mockMvc.perform(delete("/users/{userId}/comments/{commentId}", commentAuthor.getId(), comment.getId()))
                .andExpect(status().isNoContent());
        assertEquals(0L, commentCountService.getPublishedCommentsCount(event.getId()));
        assertEquals(
                Map.of(),
                commentCountService.getPublishedCommentsCountByAuthors(List.of(commentAuthor.getId()))
        );

        mockMvc.perform(get("/events/{eventId}/comments", event.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/users/{userId}/comments", commentAuthor.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].text").value("Обновлённый комментарий"))
                .andExpect(jsonPath("$[0].status").value("DELETED"))
                .andExpect(jsonPath("$[0].deletedBy").value("AUTHOR"));

        mockMvc.perform(patch("/admin/comments/{commentId}/restore", comment.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void eventOwnerAndAdminShouldModerateComment() throws Exception {
        mockMvc.perform(post("/users/{userId}/events/{eventId}/comments", commentAuthor.getId(), event.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Комментарий к событию\"}"))
                .andExpect(status().isCreated());
        Comment comment = findFirstComment();

        mockMvc.perform(delete(
                        "/users/{userId}/events/{eventId}/comments/{commentId}",
                        eventOwner.getId(),
                        event.getId(),
                        comment.getId()
                ))
                .andExpect(status().isNoContent());
        Comment deletedByOwner = findComment(comment.getId());
        assertEquals(CommentDeletionSource.EVENT_OWNER, deletedByOwner.getDeletedBy());

        mockMvc.perform(get("/admin/comments")
                        .param("statuses", "DELETED")
                        .param("authors", commentAuthor.getId().toString())
                        .param("events", event.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(comment.getId()));

        mockMvc.perform(patch(
                        "/users/{userId}/events/{eventId}/comments/{commentId}/restore",
                        eventOwner.getId(),
                        event.getId(),
                        comment.getId()
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mockMvc.perform(delete("/admin/comments/{commentId}", comment.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/admin/comments/{commentId}/restore", comment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        Comment restored = findComment(comment.getId());
        assertEquals(CommentStatus.PUBLISHED, restored.getStatus());
    }

    private Comment findFirstComment() {
        entityManager.flush();
        entityManager.clear();
        return entityManager.createQuery("select c from Comment c order by c.id", Comment.class)
                .setMaxResults(1)
                .getSingleResult();
    }

    private Comment findComment(Long commentId) {
        entityManager.flush();
        entityManager.clear();
        return entityManager.find(Comment.class, commentId);
    }

    private Event makePublishedEvent(User owner, Category category) {
        Event publishedEvent = new Event();
        publishedEvent.setAnnotation("Very interesting annotation");
        publishedEvent.setDescription("Very interesting event description");
        publishedEvent.setTitle("Concert");
        publishedEvent.setCategory(category);
        publishedEvent.setInitiator(owner);
        publishedEvent.setEventDate(LocalDateTime.now().plusDays(1));
        publishedEvent.setCreatedOn(LocalDateTime.now());
        publishedEvent.setPublishedOn(LocalDateTime.now());
        publishedEvent.setLat(55.75F);
        publishedEvent.setLon(37.61F);
        publishedEvent.setPaid(false);
        publishedEvent.setParticipantLimit(0);
        publishedEvent.setRequestModeration(true);
        publishedEvent.setConfirmedRequests(0L);
        publishedEvent.setState(EventState.PUBLISHED);
        return publishedEvent;
    }
}
