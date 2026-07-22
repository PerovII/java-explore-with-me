package ru.practicum.comment.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.category.model.Category;
import ru.practicum.category.repository.CategoryRepository;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.model.CommentDeletionSource;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.compilation.repository.CompilationRepository;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.request.repository.ParticipationRequestRepository;
import ru.practicum.user.model.User;
import ru.practicum.user.repository.UserRepository;

import java.time.LocalDateTime;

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
class CommentControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private CompilationRepository compilationRepository;

    @Autowired
    private ParticipationRequestRepository requestRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    private User eventOwner;
    private User commentAuthor;
    private Event event;

    @BeforeEach
    void setUp() {
        commentRepository.deleteAll();
        compilationRepository.deleteAll();
        requestRepository.deleteAll();
        eventRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();

        eventOwner = userRepository.save(new User(null, "Owner", "owner@mail.ru"));
        commentAuthor = userRepository.save(new User(null, "Author", "author@mail.ru"));
        Category category = categoryRepository.save(new Category(null, "Concerts"));
        event = eventRepository.save(makePublishedEvent(eventOwner, category));
    }

    @Test
    void authorShouldCreateUpdateAndSoftDeleteComment() throws Exception {
        mockMvc.perform(post("/users/{userId}/events/{eventId}/comments", commentAuthor.getId(), event.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"  Первый комментарий  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.text").value("Первый комментарий"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        Comment comment = commentRepository.findAll().getFirst();
        mockMvc.perform(patch("/users/{userId}/comments/{commentId}", commentAuthor.getId(), comment.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Обновлённый комментарий\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Обновлённый комментарий"));

        mockMvc.perform(delete("/users/{userId}/comments/{commentId}", commentAuthor.getId(), comment.getId()))
                .andExpect(status().isNoContent());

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
        Comment comment = commentRepository.findAll().getFirst();

        mockMvc.perform(delete(
                        "/users/{userId}/events/{eventId}/comments/{commentId}",
                        eventOwner.getId(),
                        event.getId(),
                        comment.getId()
                ))
                .andExpect(status().isNoContent());
        Comment deletedByOwner = commentRepository.findById(comment.getId()).orElseThrow();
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

        Comment restored = commentRepository.findById(comment.getId()).orElseThrow();
        assertEquals(CommentStatus.PUBLISHED, restored.getStatus());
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
