package ru.practicum.event.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import ru.practicum.category.model.Category;
import ru.practicum.event.dto.EventShortDto;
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
class EventQueryServiceImplTest {
    @Mock
    private EventRepository eventRepository;

    @Mock
    private EventLookupService eventLookupService;

    @Mock
    private EventValidator eventValidator;

    @Mock
    private EventViewService eventViewService;

    @InjectMocks
    private EventQueryServiceImpl eventQueryService;

    @Test
    void getPublicEventsShouldUseDatabasePaginationWhenSortedByEventDate() {
        Event event = makeEvent();
        event.setState(EventState.PUBLISHED);
        ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);

        when(eventRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(event)));
        when(eventViewService.getViews(List.of(event))).thenReturn(Map.of(1L, 7L));

        List<EventShortDto> actual = eventQueryService.getPublicEvents(
                null,
                null,
                null,
                null,
                null,
                false,
                EventValidator.SORT_BY_EVENT_DATE,
                5,
                10,
                "/events",
                "127.0.0.1"
        );

        verify(eventViewService).saveHit("/events", "127.0.0.1");
        verify(eventRepository).findAll(any(Specification.class), pageCaptor.capture());
        assertAll(
                () -> assertEquals(5L, pageCaptor.getValue().getOffset()),
                () -> assertEquals(10, pageCaptor.getValue().getPageSize()),
                () -> assertEquals(7L, actual.get(0).getViews())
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
