package ru.practicum.event.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.category.model.Category;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.event.EventMapper;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.LocationDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.dto.UpdateEventAdminRequest;
import ru.practicum.event.dto.UpdateEventUserRequest;
import ru.practicum.event.dto.UserEventStateAction;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventCommandServiceImpl implements EventCommandService {
    private final EventRepository eventRepository;
    private final EventLookupService eventLookupService;
    private final EventValidator eventValidator;
    private final EventModerationService eventModerationService;
    private final EventViewService eventViewService;
    private final CommentCountService commentCountService;

    @Override
    @Transactional
    public EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminRequest request) {
        Event event = eventLookupService.getEvent(eventId);
        updateCommonFields(event, request.getAnnotation(), request.getCategory(), request.getDescription(),
                request.getEventDate(), request.getLocation(), request.getPaid(), request.getParticipantLimit(),
                request.getRequestModeration(), request.getTitle(), true);

        eventModerationService.applyAdminStateAction(event, request.getStateAction());

        Map<Long, Long> views = eventViewService.getViewsByEventIds(List.of(event.getId()));
        Long commentsCount = commentCountService.getPublishedCommentsCount(event.getId());
        log.info("Событие обновлено администратором: id={}", event.getId());
        return EventMapper.toFullDto(event, views.getOrDefault(event.getId(), 0L), commentsCount);
    }

    @Override
    @Transactional
    public EventFullDto addEvent(Long userId, NewEventDto newEventDto) {
        User initiator = eventLookupService.getUser(userId);
        Category category = eventLookupService.getCategory(newEventDto.getCategory());
        LocalDateTime eventDate = DateTimeUtils.parse(newEventDto.getEventDate());
        eventValidator.checkNewEventDate(eventDate);

        Event event = eventRepository.save(EventMapper.toEntity(newEventDto, category, initiator));
        log.info("Событие создано: id={}, initiator={}", event.getId(), userId);
        return EventMapper.toFullDto(event, 0L, 0L);
    }

    @Override
    @Transactional
    public EventFullDto updateUserEvent(Long userId, Long eventId, UpdateEventUserRequest request) {
        eventLookupService.checkUserExists(userId);
        Event event = eventLookupService.getUserEvent(userId, eventId);
        eventValidator.checkUserCanUpdate(event);

        updateCommonFields(event, request.getAnnotation(), request.getCategory(), request.getDescription(),
                request.getEventDate(), request.getLocation(), request.getPaid(), request.getParticipantLimit(),
                request.getRequestModeration(), request.getTitle(), false);
        applyUserStateAction(event, request.getStateAction());

        Map<Long, Long> views = eventViewService.getViewsByEventIds(List.of(eventId));
        Long commentsCount = commentCountService.getPublishedCommentsCount(eventId);
        log.info("Событие обновлено пользователем: id={}, user={}", event.getId(), userId);
        return EventMapper.toFullDto(event, views.getOrDefault(eventId, 0L), commentsCount);
    }

    private void updateCommonFields(Event event,
                                    String annotation,
                                    Long categoryId,
                                    String description,
                                    String eventDateValue,
                                    LocationDto location,
                                    Boolean paid,
                                    Integer participantLimit,
                                    Boolean requestModeration,
                                    String title,
                                    boolean adminUpdate) {
        if (annotation != null) {
            event.setAnnotation(annotation);
        }
        if (categoryId != null) {
            event.setCategory(eventLookupService.getCategory(categoryId));
        }
        if (description != null) {
            event.setDescription(description);
        }
        if (eventDateValue != null) {
            LocalDateTime eventDate = DateTimeUtils.parse(eventDateValue);
            if (adminUpdate) {
                eventValidator.checkAdminEventDate(eventDate);
            } else {
                eventValidator.checkNewEventDate(eventDate);
            }
            event.setEventDate(eventDate);
        }
        if (location != null) {
            event.setLat(location.getLat());
            event.setLon(location.getLon());
        }
        if (paid != null) {
            event.setPaid(paid);
        }
        if (participantLimit != null) {
            event.setParticipantLimit(participantLimit);
        }
        if (requestModeration != null) {
            event.setRequestModeration(requestModeration);
        }
        if (title != null) {
            event.setTitle(title);
        }
    }

    private void applyUserStateAction(Event event, UserEventStateAction stateAction) {
        if (stateAction == UserEventStateAction.CANCEL_REVIEW) {
            event.setState(EventState.CANCELED);
        } else if (stateAction == UserEventStateAction.SEND_TO_REVIEW) {
            event.setState(EventState.PENDING);
        }
    }
}
