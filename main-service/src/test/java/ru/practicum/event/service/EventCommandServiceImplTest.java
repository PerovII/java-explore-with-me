package ru.practicum.event.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.category.model.Category;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.event.dto.AdminEventStateAction;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.LocationDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.dto.UpdateEventAdminRequest;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventCommandServiceImplTest {
    @Mock
    private EventRepository eventRepository;

    @Mock
    private EventLookupService eventLookupService;

    @Mock
    private EventValidator eventValidator;

    @Mock
    private EventModerationService eventModerationService;

    @Mock
    private EventViewService eventViewService;

    @Mock
    private CommentCountService commentCountService;

    @InjectMocks
    private EventCommandServiceImpl eventCommandService;

    @Test
    void addEventShouldCreatePendingEvent() {
        User user = new User(1L, "Ivan", "ivan@mail.ru");
        Category category = new Category(1L, "Concerts");
        String eventDate = DateTimeUtils.format(LocalDateTime.now().plusHours(3));
        NewEventDto dto = new NewEventDto(
                "Very interesting annotation",
                1L,
                "Very interesting event description",
                eventDate,
                new LocationDto(55.75F, 37.61F),
                true,
                10,
                true,
                "Concert"
        );
        ArgumentCaptor<Event> eventCaptor = ArgumentCaptor.forClass(Event.class);

        when(eventLookupService.getUser(1L)).thenReturn(user);
        when(eventLookupService.getCategory(1L)).thenReturn(category);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event event = invocation.getArgument(0);
            event.setId(1L);
            return event;
        });

        EventFullDto actual = eventCommandService.addEvent(1L, dto);

        verify(eventRepository).save(eventCaptor.capture());
        Event savedEvent = eventCaptor.getValue();
        assertAll(
                () -> assertEquals(1L, actual.getId()),
                () -> assertEquals(EventState.PENDING, actual.getState()),
                () -> assertEquals(EventState.PENDING, savedEvent.getState()),
                () -> assertEquals(0L, savedEvent.getConfirmedRequests()),
                () -> assertEquals(user, savedEvent.getInitiator()),
                () -> assertEquals(category, savedEvent.getCategory())
        );
    }

    @Test
    void updateEventByAdminShouldDelegateModeration() {
        Event event = makeEvent();
        UpdateEventAdminRequest request = new UpdateEventAdminRequest();
        request.setStateAction(AdminEventStateAction.PUBLISH_EVENT);

        when(eventLookupService.getEvent(1L)).thenReturn(event);
        when(eventViewService.getViewsByEventIds(List.of(1L))).thenReturn(Map.of(1L, 5L));
        when(commentCountService.getPublishedCommentsCount(1L)).thenReturn(2L);

        EventFullDto actual = eventCommandService.updateEventByAdmin(1L, request);

        verify(eventModerationService).applyAdminStateAction(event, AdminEventStateAction.PUBLISH_EVENT);
        assertAll(
                () -> assertEquals(5L, actual.getViews()),
                () -> assertEquals(2L, actual.getCommentsCount())
        );
    }

    private Event makeEvent() {
        User user = new User(1L, "Ivan", "ivan@mail.ru");
        Category category = new Category(1L, "Concerts");
        Event event = new Event();
        event.setId(1L);
        event.setAnnotation("Very interesting annotation");
        event.setDescription("Very interesting event description");
        event.setTitle("Concert");
        event.setCategory(category);
        event.setInitiator(user);
        event.setEventDate(LocalDateTime.now().plusHours(3));
        event.setCreatedOn(LocalDateTime.now());
        event.setLat(55.75F);
        event.setLon(37.61F);
        event.setPaid(true);
        event.setParticipantLimit(10);
        event.setRequestModeration(true);
        event.setConfirmedRequests(0L);
        event.setState(EventState.PENDING);
        return event;
    }
}
