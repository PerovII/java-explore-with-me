package ru.practicum.event.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.service.CommentCountService;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.common.OffsetPageRequest;
import ru.practicum.event.EventMapper;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.event.repository.EventSpecifications;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EventQueryServiceImpl implements EventQueryService {
    private static final int VIEW_SORT_CHUNK_SIZE = 100;

    private final EventRepository eventRepository;
    private final EventLookupService eventLookupService;
    private final EventValidator eventValidator;
    private final EventViewService eventViewService;
    private final CommentCountService commentCountService;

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
        eventValidator.checkDateRange(start, end);

        Specification<Event> specification = Specification.where(EventSpecifications.hasInitiators(users))
                .and(EventSpecifications.hasStates(states))
                .and(EventSpecifications.hasCategories(categories))
                .and(EventSpecifications.startsNotBefore(start))
                .and(EventSpecifications.endsNotAfter(end));

        List<Event> events = eventRepository.findAll(
                specification,
                new OffsetPageRequest(from, size, Sort.by("id").ascending())
        ).getContent();
        Map<Long, Long> views = eventViewService.getViews(events);
        Map<Long, Long> commentsCount = getCommentsCount(events);
        return events.stream()
                .map(event -> EventMapper.toFullDto(
                        event,
                        views.getOrDefault(event.getId(), 0L),
                        commentsCount.getOrDefault(event.getId(), 0L)
                ))
                .toList();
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
        eventViewService.saveHit(uri, ip);
        LocalDateTime start = DateTimeUtils.parse(rangeStart);
        LocalDateTime end = DateTimeUtils.parse(rangeEnd);
        if (start == null && end == null) {
            start = LocalDateTime.now();
        }
        eventValidator.checkDateRange(start, end);
        eventValidator.checkSort(sort);

        Specification<Event> specification = Specification.where(EventSpecifications.hasStates(List.of(EventState.PUBLISHED)))
                .and(EventSpecifications.hasText(text))
                .and(EventSpecifications.hasCategories(categories))
                .and(EventSpecifications.hasPaid(paid))
                .and(EventSpecifications.startsNotBefore(start))
                .and(EventSpecifications.endsNotAfter(end))
                .and(EventSpecifications.isAvailable(onlyAvailable));

        if (EventValidator.SORT_BY_VIEWS.equals(sort)) {
            return getPublicEventsSortedByViews(specification, from, size);
        }

        List<Event> events = eventRepository.findAll(
                specification,
                new OffsetPageRequest(from, size, Sort.by("eventDate").ascending())
        ).getContent();
        Map<Long, Long> views = eventViewService.getViews(events);
        Map<Long, Long> commentsCount = getCommentsCount(events);
        return events.stream()
                .map(event -> EventMapper.toShortDto(
                        event,
                        views.getOrDefault(event.getId(), 0L),
                        commentsCount.getOrDefault(event.getId(), 0L)
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventFullDto getPublicEvent(Long eventId, String uri, String ip) {
        eventViewService.saveHit(uri, ip);
        Event event = eventLookupService.getPublishedEvent(eventId);
        Map<Long, Long> views = eventViewService.getViewsByEventIds(List.of(eventId));
        Long commentsCount = commentCountService.getPublishedCommentsCount(eventId);
        return EventMapper.toFullDto(event, views.getOrDefault(eventId, 0L), commentsCount);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventShortDto> getUserEvents(Long userId, int from, int size) {
        eventLookupService.checkUserExists(userId);
        List<Event> events = eventRepository.findAllByInitiatorId(
                userId,
                new OffsetPageRequest(from, size, Sort.by("id").ascending())
        );
        Map<Long, Long> views = eventViewService.getViews(events);
        Map<Long, Long> commentsCount = getCommentsCount(events);
        return events.stream()
                .map(event -> EventMapper.toShortDto(
                        event,
                        views.getOrDefault(event.getId(), 0L),
                        commentsCount.getOrDefault(event.getId(), 0L)
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EventFullDto getUserEvent(Long userId, Long eventId) {
        eventLookupService.checkUserExists(userId);
        Event event = eventLookupService.getUserEvent(userId, eventId);
        Map<Long, Long> views = eventViewService.getViewsByEventIds(List.of(eventId));
        Long commentsCount = commentCountService.getPublishedCommentsCount(eventId);
        return EventMapper.toFullDto(event, views.getOrDefault(eventId, 0L), commentsCount);
    }

    private List<EventShortDto> getPublicEventsSortedByViews(Specification<Event> specification, int from, int size) {
        Map<Long, Long> views = eventViewService.getEventViews();
        List<Long> viewedEventIds = List.copyOf(views.keySet());
        List<Event> viewedEvents = getViewedEventsPage(specification, viewedEventIds, from + size);
        List<Event> events = new ArrayList<>();

        if (from < viewedEvents.size()) {
            events.addAll(viewedEvents.subList(from, Math.min(viewedEvents.size(), from + size)));
        }

        int remainingSize = size - events.size();
        if (remainingSize > 0) {
            int fromWithoutViews = Math.max(0, from - viewedEvents.size());
            List<Event> eventsWithoutViews = eventRepository.findAll(
                    specification.and(EventSpecifications.hasNoIds(viewedEventIds)),
                    new OffsetPageRequest(fromWithoutViews, remainingSize, Sort.by("eventDate").ascending())
            ).getContent();
            events.addAll(eventsWithoutViews);
        }

        Map<Long, Long> commentsCount = getCommentsCount(events);
        return events.stream()
                .map(event -> EventMapper.toShortDto(
                        event,
                        views.getOrDefault(event.getId(), 0L),
                        commentsCount.getOrDefault(event.getId(), 0L)
                ))
                .toList();
    }

    private Map<Long, Long> getCommentsCount(List<Event> events) {
        return commentCountService.getPublishedCommentsCount(events.stream()
                .map(Event::getId)
                .toList());
    }

    private List<Event> getViewedEventsPage(Specification<Event> specification, List<Long> viewedEventIds, int limit) {
        List<Event> events = new ArrayList<>();

        for (int from = 0; from < viewedEventIds.size() && events.size() < limit; from += VIEW_SORT_CHUNK_SIZE) {
            List<Long> chunk = viewedEventIds.subList(from, Math.min(from + VIEW_SORT_CHUNK_SIZE, viewedEventIds.size()));
            List<Event> chunkEvents = eventRepository.findAll(specification.and(EventSpecifications.hasIds(chunk)));
            Map<Long, Event> eventsById = new HashMap<>();
            for (Event event : chunkEvents) {
                eventsById.put(event.getId(), event);
            }

            for (Long eventId : chunk) {
                Event event = eventsById.get(eventId);
                if (event != null) {
                    events.add(event);
                    if (events.size() == limit) {
                        return events;
                    }
                }
            }
        }

        return events;
    }
}
