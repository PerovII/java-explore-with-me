package ru.practicum.event.repository;

import org.springframework.data.jpa.domain.Specification;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventState;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public class EventSpecifications {
    public static Specification<Event> hasInitiators(List<Long> users) {
        return (root, query, criteriaBuilder) -> users == null || users.isEmpty()
                ? null
                : root.get("initiator").get("id").in(users);
    }

    public static Specification<Event> hasStates(List<EventState> states) {
        return (root, query, criteriaBuilder) -> states == null || states.isEmpty()
                ? null
                : root.get("state").in(states);
    }

    public static Specification<Event> hasCategories(List<Long> categories) {
        return (root, query, criteriaBuilder) -> categories == null || categories.isEmpty()
                ? null
                : root.get("category").get("id").in(categories);
    }

    public static Specification<Event> hasIds(Collection<Long> ids) {
        return (root, query, criteriaBuilder) -> ids == null || ids.isEmpty()
                ? null
                : root.get("id").in(ids);
    }

    public static Specification<Event> hasNoIds(Collection<Long> ids) {
        return (root, query, criteriaBuilder) -> ids == null || ids.isEmpty()
                ? null
                : criteriaBuilder.not(root.get("id").in(ids));
    }

    public static Specification<Event> hasPaid(Boolean paid) {
        return (root, query, criteriaBuilder) -> paid == null
                ? null
                : criteriaBuilder.equal(root.get("paid"), paid);
    }

    public static Specification<Event> hasText(String text) {
        return (root, query, criteriaBuilder) -> {
            if (text == null || text.isBlank()) {
                return null;
            }
            String pattern = "%" + text.toLowerCase() + "%";
            return criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("annotation")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)
            );
        };
    }

    public static Specification<Event> startsNotBefore(LocalDateTime start) {
        return (root, query, criteriaBuilder) -> start == null
                ? null
                : criteriaBuilder.greaterThanOrEqualTo(root.get("eventDate"), start);
    }

    public static Specification<Event> endsNotAfter(LocalDateTime end) {
        return (root, query, criteriaBuilder) -> end == null
                ? null
                : criteriaBuilder.lessThanOrEqualTo(root.get("eventDate"), end);
    }

    public static Specification<Event> isAvailable(Boolean onlyAvailable) {
        return (root, query, criteriaBuilder) -> Boolean.TRUE.equals(onlyAvailable)
                ? criteriaBuilder.or(
                        criteriaBuilder.equal(root.get("participantLimit"), 0),
                        criteriaBuilder.lt(root.get("confirmedRequests"), root.get("participantLimit"))
                )
                : null;
    }
}
