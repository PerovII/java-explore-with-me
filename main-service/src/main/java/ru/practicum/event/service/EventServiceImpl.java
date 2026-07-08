package ru.practicum.event.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.category.model.Category;
import ru.practicum.category.repository.CategoryRepository;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.common.OffsetPageRequest;
import ru.practicum.event.EventMapper;
import ru.practicum.event.dto.AdminEventStateAction;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.dto.UpdateEventAdminRequest;
import ru.practicum.event.dto.UpdateEventUserRequest;
import ru.practicum.event.dto.UserEventStateAction;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.event.repository.EventSpecifications;
import ru.practicum.exception.BadRequestException;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.stats.MainStatsClient;
import ru.practicum.user.model.User;
import ru.practicum.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventServiceImpl implements EventService {
    private static final int NEW_EVENT_MIN_HOURS = 2;
    private static final int PUBLISH_EVENT_MIN_HOURS = 1;
    private static final String SORT_BY_EVENT_DATE = "EVENT_DATE";
    private static final String SORT_BY_VIEWS = "VIEWS";

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final MainStatsClient statsClient;

    @Override
    @Transactional(readOnly = true)
    public List<EventFullDto> getEventsByAdmin(List<Long> users,
                                               List<EventState> states,
                                               List<Long> categories,
                                               String rangeStart,
                                               String rangeEnd,
                                               int from,
                                               int size) {
        LocalDateTime start = DateTimeUtils.parse(rangeStart);
        LocalDateTime end = DateTimeUtils.parse(rangeEnd);
        checkDateRange(start, end);

        Specification<Event> specification = Specification.where(EventSpecifications.hasInitiators(users))
                .and(EventSpecifications.hasStates(states))
                .and(EventSpecifications.hasCategories(categories))
                .and(EventSpecifications.startsNotBefore(start))
                .and(EventSpecifications.endsNotAfter(end));

        List<Event> events = eventRepository.findAll(
                specification,
                new OffsetPageRequest(from, size, Sort.by("id").ascending())
        ).getContent();
        Map<Long, Long> views = getViews(events);
        return events.stream()
                .map(event -> EventMapper.toFullDto(event, views.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional
    public EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminRequest request) {
        Event event = getEventEntity(eventId);
        updateCommonFields(event, request.getAnnotation(), request.getCategory(), request.getDescription(),
                request.getEventDate(), request.getLocation(), request.getPaid(), request.getParticipantLimit(),
                request.getRequestModeration(), request.getTitle(), PUBLISH_EVENT_MIN_HOURS);

        if (request.getStateAction() == AdminEventStateAction.PUBLISH_EVENT) {
            publishEvent(event);
        } else if (request.getStateAction() == AdminEventStateAction.REJECT_EVENT) {
            rejectEvent(event);
        }

        Map<Long, Long> views = statsClient.getViewsByEventIds(List.of(event.getId()));
        log.info("Событие обновлено администратором: id={}", event.getId());
        return EventMapper.toFullDto(event, views.getOrDefault(event.getId(), 0L));
    }

    @Override
    @Transactional(readOnly = true)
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
        statsClient.saveHit(uri, ip);
        LocalDateTime start = DateTimeUtils.parse(rangeStart);
        LocalDateTime end = DateTimeUtils.parse(rangeEnd);
        if (start == null && end == null) {
            start = LocalDateTime.now();
        }
        checkDateRange(start, end);

        Specification<Event> specification = Specification.where(EventSpecifications.hasStates(List.of(EventState.PUBLISHED)))
                .and(EventSpecifications.hasText(text))
                .and(EventSpecifications.hasCategories(categories))
                .and(EventSpecifications.hasPaid(paid))
                .and(EventSpecifications.startsNotBefore(start))
                .and(EventSpecifications.endsNotAfter(end))
                .and(EventSpecifications.isAvailable(onlyAvailable));

        List<Event> events = eventRepository.findAll(specification, Sort.by("eventDate").ascending());
        Map<Long, Long> views = getViews(events);

        List<EventShortDto> result = events.stream()
                .map(event -> EventMapper.toShortDto(event, views.getOrDefault(event.getId(), 0L)))
                .toList();

        if (sort != null && sort.equals(SORT_BY_VIEWS)) {
            result = result.stream()
                    .sorted(Comparator.comparing(EventShortDto::getViews).reversed())
                    .toList();
        } else if (sort != null && !sort.equals(SORT_BY_EVENT_DATE)) {
            throw new BadRequestException("Неизвестный тип сортировки событий: " + sort);
        }

        return result.stream()
                .skip(from)
                .limit(size)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventFullDto getPublicEvent(Long eventId, String uri, String ip) {
        statsClient.saveHit(uri, ip);
        Event event = eventRepository.findByIdAndState(eventId, EventState.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Опубликованное событие с id=" + eventId + " не найдено"));
        Map<Long, Long> views = statsClient.getViewsByEventIds(List.of(eventId));
        return EventMapper.toFullDto(event, views.getOrDefault(eventId, 0L));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventShortDto> getUserEvents(Long userId, int from, int size) {
        checkUserExists(userId);
        List<Event> events = eventRepository.findAllByInitiatorId(
                userId,
                new OffsetPageRequest(from, size, Sort.by("id").ascending())
        );
        Map<Long, Long> views = getViews(events);
        return events.stream()
                .map(event -> EventMapper.toShortDto(event, views.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional
    public EventFullDto addEvent(Long userId, NewEventDto newEventDto) {
        User initiator = getUserEntity(userId);
        Category category = getCategoryEntity(newEventDto.getCategory());
        LocalDateTime eventDate = DateTimeUtils.parse(newEventDto.getEventDate());
        checkEventDate(eventDate, NEW_EVENT_MIN_HOURS);

        Event event = eventRepository.save(EventMapper.toEntity(newEventDto, category, initiator));
        log.info("Событие создано: id={}, initiator={}", event.getId(), userId);
        return EventMapper.toFullDto(event, 0L);
    }

    @Override
    @Transactional(readOnly = true)
    public EventFullDto getUserEvent(Long userId, Long eventId) {
        checkUserExists(userId);
        Event event = getUserEventEntity(userId, eventId);
        Map<Long, Long> views = statsClient.getViewsByEventIds(List.of(eventId));
        return EventMapper.toFullDto(event, views.getOrDefault(eventId, 0L));
    }

    @Override
    @Transactional
    public EventFullDto updateUserEvent(Long userId, Long eventId, UpdateEventUserRequest request) {
        checkUserExists(userId);
        Event event = getUserEventEntity(userId, eventId);
        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Нельзя изменить опубликованное событие");
        }

        updateCommonFields(event, request.getAnnotation(), request.getCategory(), request.getDescription(),
                request.getEventDate(), request.getLocation(), request.getPaid(), request.getParticipantLimit(),
                request.getRequestModeration(), request.getTitle(), NEW_EVENT_MIN_HOURS);

        if (request.getStateAction() == UserEventStateAction.CANCEL_REVIEW) {
            event.setState(EventState.CANCELED);
        } else if (request.getStateAction() == UserEventStateAction.SEND_TO_REVIEW) {
            event.setState(EventState.PENDING);
        }

        Map<Long, Long> views = statsClient.getViewsByEventIds(List.of(eventId));
        log.info("Событие обновлено пользователем: id={}, user={}", event.getId(), userId);
        return EventMapper.toFullDto(event, views.getOrDefault(eventId, 0L));
    }

    private void updateCommonFields(Event event,
                                    String annotation,
                                    Long categoryId,
                                    String description,
                                    String eventDateValue,
                                    ru.practicum.event.dto.LocationDto location,
                                    Boolean paid,
                                    Integer participantLimit,
                                    Boolean requestModeration,
                                    String title,
                                    int minHours) {
        if (annotation != null) {
            event.setAnnotation(annotation);
        }
        if (categoryId != null) {
            event.setCategory(getCategoryEntity(categoryId));
        }
        if (description != null) {
            event.setDescription(description);
        }
        if (eventDateValue != null) {
            LocalDateTime eventDate = DateTimeUtils.parse(eventDateValue);
            checkEventDate(eventDate, minHours);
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

    private void publishEvent(Event event) {
        if (event.getState() != EventState.PENDING) {
            throw new ConflictException("Опубликовать можно только событие в статусе ожидания публикации");
        }
        checkEventDate(event.getEventDate(), PUBLISH_EVENT_MIN_HOURS);
        event.setState(EventState.PUBLISHED);
        event.setPublishedOn(LocalDateTime.now());
    }

    private void rejectEvent(Event event) {
        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Нельзя отклонить уже опубликованное событие");
        }
        event.setState(EventState.CANCELED);
    }

    private void checkDateRange(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new BadRequestException("Дата начала диапазона не может быть позже даты окончания");
        }
    }

    private void checkEventDate(LocalDateTime eventDate, int minHours) {
        if (eventDate == null || eventDate.isBefore(LocalDateTime.now().plusHours(minHours))) {
            throw new BadRequestException("Дата события должна быть не раньше чем через " + minHours + " ч.");
        }
    }

    private Map<Long, Long> getViews(List<Event> events) {
        return statsClient.getViewsByEventIds(events.stream()
                .map(Event::getId)
                .toList());
    }

    private User getUserEntity(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
    }

    private void checkUserExists(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("Пользователь с id=" + userId + " не найден");
        }
    }

    private Category getCategoryEntity(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Категория с id=" + categoryId + " не найдена"));
    }

    private Event getEventEntity(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
    }

    private Event getUserEventEntity(Long userId, Long eventId) {
        return eventRepository.findByIdAndInitiatorId(eventId, userId)
                .orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " у пользователя не найдено"));
    }
}
