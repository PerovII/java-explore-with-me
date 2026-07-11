package ru.practicum.event.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.practicum.event.model.Event;
import ru.practicum.stats.MainStatsClient;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EventViewService {
    private final MainStatsClient statsClient;

    public void saveHit(String uri, String ip) {
        statsClient.saveHit(uri, ip);
    }

    public Map<Long, Long> getViews(List<Event> events) {
        return getViewsByEventIds(events.stream()
                .map(Event::getId)
                .toList());
    }

    public Map<Long, Long> getViewsByEventIds(List<Long> eventIds) {
        return statsClient.getViewsByEventIds(eventIds);
    }

    public Map<Long, Long> getEventViews() {
        return statsClient.getEventViews();
    }
}
