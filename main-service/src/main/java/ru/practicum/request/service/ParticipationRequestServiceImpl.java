package ru.practicum.request.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.BadRequestException;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.request.ParticipationRequestMapper;
import ru.practicum.request.dto.EventRequestStatusUpdateRequest;
import ru.practicum.request.dto.EventRequestStatusUpdateResult;
import ru.practicum.request.dto.ParticipationRequestDto;
import ru.practicum.request.model.ParticipationRequest;
import ru.practicum.request.model.RequestStatus;
import ru.practicum.request.repository.ParticipationRequestRepository;
import ru.practicum.user.model.User;
import ru.practicum.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipationRequestServiceImpl implements ParticipationRequestService {
    private final ParticipationRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ParticipationRequestDto> getEventRequests(Long userId, Long eventId) {
        getOwnedEvent(userId, eventId);
        return requestRepository.findAllByEventId(eventId)
                .stream()
                .map(ParticipationRequestMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public EventRequestStatusUpdateResult updateEventRequests(Long userId,
                                                              Long eventId,
                                                              EventRequestStatusUpdateRequest request) {
        Event event = getOwnedEvent(userId, eventId);
        if (request.getStatus() != RequestStatus.CONFIRMED && request.getStatus() != RequestStatus.REJECTED) {
            throw new BadRequestException("Заявкам можно установить только статус CONFIRMED или REJECTED");
        }
        if (request.getRequestIds() == null || request.getRequestIds().isEmpty()) {
            return new EventRequestStatusUpdateResult();
        }

        List<ParticipationRequest> requests = requestRepository.findAllByIdInAndEventId(
                request.getRequestIds(),
                eventId
        );
        if (requests.size() != request.getRequestIds().size()) {
            throw new NotFoundException("Одна или несколько заявок не найдены");
        }

        EventRequestStatusUpdateResult result = new EventRequestStatusUpdateResult();
        for (ParticipationRequest participationRequest : requests) {
            if (participationRequest.getStatus() != RequestStatus.PENDING) {
                throw new ConflictException("Изменить можно только заявки в статусе PENDING");
            }

            if (request.getStatus() == RequestStatus.REJECTED) {
                participationRequest.setStatus(RequestStatus.REJECTED);
                result.getRejectedRequests().add(ParticipationRequestMapper.toDto(participationRequest));
            } else {
                confirmRequest(event, participationRequest);
                result.getConfirmedRequests().add(ParticipationRequestMapper.toDto(participationRequest));
            }
        }

        if (isLimitReached(event)) {
            List<ParticipationRequest> pendingRequests = requestRepository.findAllByEventIdAndStatus(
                    eventId,
                    RequestStatus.PENDING
            );
            for (ParticipationRequest pendingRequest : pendingRequests) {
                pendingRequest.setStatus(RequestStatus.REJECTED);
                result.getRejectedRequests().add(ParticipationRequestMapper.toDto(pendingRequest));
            }
        }

        log.info("Заявки к событию обновлены: eventId={}, status={}", eventId, request.getStatus());
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParticipationRequestDto> getUserRequests(Long userId) {
        checkUserExists(userId);
        return requestRepository.findAllByRequesterId(userId)
                .stream()
                .map(ParticipationRequestMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public ParticipationRequestDto addRequest(Long userId, Long eventId) {
        User requester = getUserEntity(userId);
        Event event = getEventEntity(eventId);

        if (event.getInitiator().getId().equals(userId)) {
            throw new ConflictException("Инициатор события не может подать заявку на участие");
        }
        if (event.getState() != EventState.PUBLISHED) {
            throw new ConflictException("Подать заявку можно только на опубликованное событие");
        }
        if (requestRepository.existsByRequesterIdAndEventId(userId, eventId)) {
            throw new ConflictException("Заявка на участие уже существует");
        }
        if (isLimitReached(event)) {
            throw new ConflictException("Лимит заявок на участие исчерпан");
        }

        ParticipationRequest participationRequest = new ParticipationRequest();
        participationRequest.setRequester(requester);
        participationRequest.setEvent(event);
        participationRequest.setCreated(LocalDateTime.now());
        if (event.getParticipantLimit() == 0 || !event.getRequestModeration()) {
            participationRequest.setStatus(RequestStatus.CONFIRMED);
            event.setConfirmedRequests(event.getConfirmedRequests() + 1);
        } else {
            participationRequest.setStatus(RequestStatus.PENDING);
        }

        ParticipationRequest savedRequest = requestRepository.save(participationRequest);
        log.info("Заявка создана: id={}, requester={}, event={}", savedRequest.getId(), userId, eventId);
        return ParticipationRequestMapper.toDto(savedRequest);
    }

    @Override
    @Transactional
    public ParticipationRequestDto cancelRequest(Long userId, Long requestId) {
        checkUserExists(userId);
        ParticipationRequest request = requestRepository.findByIdAndRequesterId(requestId, userId)
                .orElseThrow(() -> new NotFoundException("Заявка с id=" + requestId + " не найдена"));
        if (request.getStatus() == RequestStatus.CONFIRMED) {
            Event event = request.getEvent();
            event.setConfirmedRequests(Math.max(0, event.getConfirmedRequests() - 1));
        }
        request.setStatus(RequestStatus.CANCELED);
        log.info("Заявка отменена: id={}, requester={}", requestId, userId);
        return ParticipationRequestMapper.toDto(request);
    }

    private void confirmRequest(Event event, ParticipationRequest request) {
        if (isLimitReached(event)) {
            throw new ConflictException("Лимит заявок на участие исчерпан");
        }
        request.setStatus(RequestStatus.CONFIRMED);
        event.setConfirmedRequests(event.getConfirmedRequests() + 1);
    }

    private boolean isLimitReached(Event event) {
        return event.getParticipantLimit() > 0
                && event.getConfirmedRequests() >= event.getParticipantLimit();
    }

    private Event getOwnedEvent(Long userId, Long eventId) {
        checkUserExists(userId);
        return eventRepository.findByIdAndInitiatorId(eventId, userId)
                .orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " у пользователя не найдено"));
    }

    private Event getEventEntity(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException("Событие с id=" + eventId + " не найдено"));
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
}
