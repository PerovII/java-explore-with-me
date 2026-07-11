package ru.practicum.event.service;

import org.springframework.stereotype.Component;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.exception.BadRequestException;
import ru.practicum.exception.ConflictException;

import java.time.LocalDateTime;

@Component
public class EventValidator {
    public static final String SORT_BY_EVENT_DATE = "EVENT_DATE";
    public static final String SORT_BY_VIEWS = "VIEWS";

    private static final int NEW_EVENT_MIN_HOURS = 2;
    private static final int PUBLISH_EVENT_MIN_HOURS = 1;

    public void checkDateRange(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new BadRequestException("Дата начала диапазона не может быть позже даты окончания");
        }
    }

    public void checkNewEventDate(LocalDateTime eventDate) {
        checkEventDate(eventDate, NEW_EVENT_MIN_HOURS);
    }

    public void checkAdminEventDate(LocalDateTime eventDate) {
        checkEventDate(eventDate, PUBLISH_EVENT_MIN_HOURS);
    }

    public void checkSort(String sort) {
        if (sort != null && !SORT_BY_EVENT_DATE.equals(sort) && !SORT_BY_VIEWS.equals(sort)) {
            throw new BadRequestException("Неизвестный тип сортировки событий: " + sort);
        }
    }

    public void checkUserCanUpdate(Event event) {
        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Нельзя изменить опубликованное событие");
        }
    }

    public void checkCanPublish(Event event) {
        if (event.getState() != EventState.PENDING) {
            throw new ConflictException("Опубликовать можно только событие в статусе ожидания публикации");
        }
    }

    public void checkCanReject(Event event) {
        if (event.getState() == EventState.PUBLISHED) {
            throw new ConflictException("Нельзя отклонить уже опубликованное событие");
        }
    }

    private void checkEventDate(LocalDateTime eventDate, int minHours) {
        if (eventDate == null || eventDate.isBefore(LocalDateTime.now().plusHours(minHours))) {
            throw new BadRequestException("Дата события должна быть не раньше чем через " + minHours + " ч.");
        }
    }
}
