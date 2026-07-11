package ru.practicum.stats;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import ru.practicum.common.DateTimeUtils;
import ru.practicum.stats.client.StatsClient;
import ru.practicum.stats.dto.EndpointHitDto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class MainStatsClient {
    private static final String APP_NAME = "ewm-main-service";
    private static final LocalDateTime STATS_START = LocalDateTime.of(2000, 1, 1, 0, 0);

    private final StatsClient statsClient;

    public void saveHit(String uri, String ip) {
        EndpointHitDto hit = new EndpointHitDto(null, APP_NAME, uri, ip, DateTimeUtils.format(LocalDateTime.now()));
        try {
            statsClient.hit(hit);
        } catch (RuntimeException exception) {
            log.warn("Не удалось сохранить обращение в сервисе статистики: {}", exception.getMessage());
        }
    }

    public Map<Long, Long> getViewsByEventIds(Collection<Long> eventIds) {
        List<String> uris = eventIds.stream()
                .distinct()
                .map(id -> "/events/" + id)
                .toList();
        Map<String, Long> viewsByUri = getViewsByUris(uris);
        Map<Long, Long> viewsByEventId = new LinkedHashMap<>();
        for (Long eventId : eventIds) {
            viewsByEventId.put(eventId, viewsByUri.getOrDefault("/events/" + eventId, 0L));
        }
        return viewsByEventId;
    }

    public Map<String, Long> getViewsByUris(Collection<String> uris) {
        if (uris == null || uris.isEmpty()) {
            return Map.of();
        }

        ResponseEntity<Object> response;
        try {
            response = statsClient.getStats(STATS_START, LocalDateTime.now().plusSeconds(1), List.copyOf(uris), true);
        } catch (RuntimeException exception) {
            log.warn("Не удалось получить статистику просмотров: {}", exception.getMessage());
            return Map.of();
        }

        Object body = response.getBody();
        if (!(body instanceof List<?> stats)) {
            return Map.of();
        }

        Map<String, Long> viewsByUri = new LinkedHashMap<>();
        for (Object item : stats) {
            if (item instanceof Map<?, ?> stat) {
                Object uri = stat.get("uri");
                Object hits = stat.get("hits");
                if (uri != null && hits instanceof Number number) {
                    viewsByUri.put(uri.toString(), number.longValue());
                }
            }
        }
        return viewsByUri;
    }

    public Map<Long, Long> getEventViews() {
        ResponseEntity<Object> response;
        try {
            response = statsClient.getStats(STATS_START, LocalDateTime.now().plusSeconds(1), null, true);
        } catch (RuntimeException exception) {
            log.warn("Не удалось получить статистику просмотров событий: {}", exception.getMessage());
            return Map.of();
        }

        Object body = response.getBody();
        if (!(body instanceof List<?> stats)) {
            return Map.of();
        }

        Map<Long, Long> viewsByEventId = new LinkedHashMap<>();
        for (Object item : stats) {
            if (item instanceof Map<?, ?> stat) {
                Object uri = stat.get("uri");
                Object hits = stat.get("hits");
                Long eventId = uri == null ? null : parseEventId(uri.toString());
                if (eventId != null && hits instanceof Number number) {
                    viewsByEventId.put(eventId, number.longValue());
                }
            }
        }
        return viewsByEventId;
    }

    private Long parseEventId(String uri) {
        String prefix = "/events/";
        if (!uri.startsWith(prefix)) {
            return null;
        }
        try {
            return Long.parseLong(uri.substring(prefix.length()));
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
