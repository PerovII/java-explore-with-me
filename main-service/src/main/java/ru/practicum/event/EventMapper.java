package ru.practicum.event;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import ru.practicum.category.CategoryMapper;
import ru.practicum.category.model.Category;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.dto.LocationDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;
import ru.practicum.user.UserMapper;
import ru.practicum.user.model.User;

import java.time.LocalDateTime;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class EventMapper {
    public static Event toEntity(NewEventDto dto, Category category, User initiator) {
        Event event = new Event();
        event.setAnnotation(dto.getAnnotation());
        event.setDescription(dto.getDescription());
        event.setTitle(dto.getTitle());
        event.setCategory(category);
        event.setInitiator(initiator);
        event.setEventDate(DateTimeUtils.parse(dto.getEventDate()));
        event.setCreatedOn(LocalDateTime.now());
        event.setLat(dto.getLocation().getLat());
        event.setLon(dto.getLocation().getLon());
        event.setPaid(dto.getPaid() != null && dto.getPaid());
        event.setParticipantLimit(dto.getParticipantLimit() == null ? 0 : dto.getParticipantLimit());
        event.setRequestModeration(dto.getRequestModeration() == null || dto.getRequestModeration());
        event.setConfirmedRequests(0L);
        event.setState(EventState.PENDING);
        return event;
    }

    public static EventFullDto toFullDto(Event event, Long views, Long commentsCount) {
        return new EventFullDto(
                event.getAnnotation(),
                CategoryMapper.toDto(event.getCategory()),
                event.getConfirmedRequests(),
                commentsCount,
                DateTimeUtils.format(event.getCreatedOn()),
                event.getDescription(),
                DateTimeUtils.format(event.getEventDate()),
                event.getId(),
                UserMapper.toShortDto(event.getInitiator()),
                new LocationDto(event.getLat(), event.getLon()),
                event.getPaid(),
                event.getParticipantLimit(),
                DateTimeUtils.format(event.getPublishedOn()),
                event.getRequestModeration(),
                event.getState(),
                event.getTitle(),
                views
        );
    }

    public static EventShortDto toShortDto(Event event, Long views, Long commentsCount) {
        return new EventShortDto(
                event.getAnnotation(),
                CategoryMapper.toDto(event.getCategory()),
                event.getConfirmedRequests(),
                commentsCount,
                DateTimeUtils.format(event.getEventDate()),
                event.getId(),
                UserMapper.toShortDto(event.getInitiator()),
                event.getPaid(),
                event.getTitle(),
                views
        );
    }
}
