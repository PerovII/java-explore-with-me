package ru.practicum.event.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.event.dto.AdminEventStateAction;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class EventModerationService {
    private final EventValidator eventValidator;

    public void applyAdminStateAction(Event event, AdminEventStateAction stateAction) {
        if (stateAction == AdminEventStateAction.PUBLISH_EVENT) {
            publishEvent(event);
        } else if (stateAction == AdminEventStateAction.REJECT_EVENT) {
            rejectEvent(event);
        }
    }

    private void publishEvent(Event event) {
        eventValidator.checkCanPublish(event);
        eventValidator.checkAdminEventDate(event.getEventDate());
        event.setState(EventState.PUBLISHED);
        event.setPublishedOn(LocalDateTime.now());
    }

    private void rejectEvent(Event event) {
        eventValidator.checkCanReject(event);
        event.setState(EventState.CANCELED);
    }
}
