package ru.practicum.event.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.dto.UpdateEventAdminRequest;
import ru.practicum.event.dto.UpdateEventUserRequest;
import ru.practicum.event.model.EventState;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {
    private final EventQueryService eventQueryService;
    private final EventCommandService eventCommandService;

    @Override
    public List<EventFullDto> getEventsByAdmin(List<Long> users,
                                               List<EventState> states,
                                               List<Long> categories,
                                               String rangeStart,
                                               String rangeEnd,
                                               int from,
                                               int size) {
        return eventQueryService.getEventsByAdmin(users, states, categories, rangeStart, rangeEnd, from, size);
    }

    @Override
    public EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminRequest request) {
        return eventCommandService.updateEventByAdmin(eventId, request);
    }

    @Override
    public List<EventShortDto> getPublicEvents(String text,
                                               List<Long> categories,
                                               Boolean paid,
                                               String rangeStart,
                                               String rangeEnd,
                                               Boolean onlyAvailable,
                                               String sort,
                                               int from,
                                               int size,
                                               String uri,
                                               String ip) {
        return eventQueryService.getPublicEvents(
                text,
                categories,
                paid,
                rangeStart,
                rangeEnd,
                onlyAvailable,
                sort,
                from,
                size,
                uri,
                ip
        );
    }

    @Override
    public EventFullDto getPublicEvent(Long eventId, String uri, String ip) {
        return eventQueryService.getPublicEvent(eventId, uri, ip);
    }

    @Override
    public List<EventShortDto> getUserEvents(Long userId, int from, int size) {
        return eventQueryService.getUserEvents(userId, from, size);
    }

    @Override
    public EventFullDto addEvent(Long userId, NewEventDto newEventDto) {
        return eventCommandService.addEvent(userId, newEventDto);
    }

    @Override
    public EventFullDto getUserEvent(Long userId, Long eventId) {
        return eventQueryService.getUserEvent(userId, eventId);
    }

    @Override
    public EventFullDto updateUserEvent(Long userId, Long eventId, UpdateEventUserRequest request) {
        return eventCommandService.updateUserEvent(userId, eventId, request);
    }
}
