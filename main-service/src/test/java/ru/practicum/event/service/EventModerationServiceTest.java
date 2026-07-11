package ru.practicum.event.service;

import org.junit.jupiter.api.Test;
import ru.practicum.event.dto.AdminEventStateAction;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.exception.ConflictException;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventModerationServiceTest {
    private final EventModerationService eventModerationService = new EventModerationService(new EventValidator());

    @Test
    void applyAdminStateActionShouldPublishPendingEvent() {
        Event event = makeEvent();

        eventModerationService.applyAdminStateAction(event, AdminEventStateAction.PUBLISH_EVENT);

        assertEquals(EventState.PUBLISHED, event.getState());
        assertNotNull(event.getPublishedOn());
    }

    @Test
    void applyAdminStateActionShouldThrowWhenPublishedEventIsRejected() {
        Event event = makeEvent();
        event.setState(EventState.PUBLISHED);

        assertThrows(
                ConflictException.class,
                () -> eventModerationService.applyAdminStateAction(event, AdminEventStateAction.REJECT_EVENT)
        );
    }

    private Event makeEvent() {
        Event event = new Event();
        event.setId(1L);
        event.setEventDate(LocalDateTime.now().plusHours(3));
        event.setState(EventState.PENDING);
        return event;
    }
}
