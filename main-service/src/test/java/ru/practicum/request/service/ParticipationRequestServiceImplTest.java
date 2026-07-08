package ru.practicum.request.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.category.model.Category;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.ConflictException;
import ru.practicum.request.dto.ParticipationRequestDto;
import ru.practicum.request.model.ParticipationRequest;
import ru.practicum.request.model.RequestStatus;
import ru.practicum.request.repository.ParticipationRequestRepository;
import ru.practicum.user.model.User;
import ru.practicum.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParticipationRequestServiceImplTest {
    @Mock
    private ParticipationRequestRepository requestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private ParticipationRequestServiceImpl requestService;

    @Test
    void addRequestShouldAutoConfirmWhenModerationDisabled() {
        User requester = new User(2L, "Petr", "petr@mail.ru");
        Event event = makeEvent();
        event.setRequestModeration(false);

        when(userRepository.findById(2L)).thenReturn(Optional.of(requester));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(requestRepository.existsByRequesterIdAndEventId(2L, 1L)).thenReturn(false);
        when(requestRepository.save(any(ParticipationRequest.class))).thenAnswer(invocation -> {
            ParticipationRequest request = invocation.getArgument(0);
            request.setId(1L);
            return request;
        });

        ParticipationRequestDto actual = requestService.addRequest(2L, 1L);

        assertAll(
                () -> assertEquals(RequestStatus.CONFIRMED, actual.getStatus()),
                () -> assertEquals(1L, event.getConfirmedRequests()),
                () -> assertEquals(2L, actual.getRequester()),
                () -> assertEquals(1L, actual.getEvent())
        );
    }

    @Test
    void addRequestShouldThrowWhenInitiatorCreatesRequest() {
        User initiator = new User(1L, "Ivan", "ivan@mail.ru");
        Event event = makeEvent();

        when(userRepository.findById(1L)).thenReturn(Optional.of(initiator));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        assertThrows(ConflictException.class, () -> requestService.addRequest(1L, 1L));
    }

    @Test
    void addRequestShouldThrowWhenEventLimitReached() {
        User requester = new User(2L, "Petr", "petr@mail.ru");
        Event event = makeEvent();
        event.setParticipantLimit(1);
        event.setConfirmedRequests(1L);

        when(userRepository.findById(2L)).thenReturn(Optional.of(requester));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(requestRepository.existsByRequesterIdAndEventId(2L, 1L)).thenReturn(false);

        assertThrows(ConflictException.class, () -> requestService.addRequest(2L, 1L));
    }

    private Event makeEvent() {
        User initiator = new User(1L, "Ivan", "ivan@mail.ru");
        Event event = new Event();
        event.setId(1L);
        event.setAnnotation("Very interesting annotation");
        event.setDescription("Very interesting event description");
        event.setTitle("Concert");
        event.setCategory(new Category(1L, "Concerts"));
        event.setInitiator(initiator);
        event.setEventDate(LocalDateTime.now().plusHours(3));
        event.setCreatedOn(LocalDateTime.now());
        event.setLat(55.75F);
        event.setLon(37.61F);
        event.setPaid(true);
        event.setParticipantLimit(10);
        event.setRequestModeration(true);
        event.setConfirmedRequests(0L);
        event.setState(EventState.PUBLISHED);
        return event;
    }
}
