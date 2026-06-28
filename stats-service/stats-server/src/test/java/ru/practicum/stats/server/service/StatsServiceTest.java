package ru.practicum.stats.server.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.stats.dto.EndpointHitDto;
import ru.practicum.stats.dto.ViewStatsDto;
import ru.practicum.stats.server.exception.InvalidDateRangeException;
import ru.practicum.stats.server.model.Hit;
import ru.practicum.stats.server.repository.HitRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {
    @Mock
    private HitRepository hitRepository;

    @InjectMocks
    private StatsServiceImpl statsService;

    @Test
    void saveHitShouldMapDtoAndSaveEntity() {
        LocalDateTime timestamp = LocalDateTime.of(2026, 1, 1, 10, 0);
        EndpointHitDto dto = new EndpointHitDto(
                null,
                "ewm-main-service",
                "/events",
                "127.0.0.1",
                "2026-01-01 10:00:00"
        );
        ArgumentCaptor<Hit> hitCaptor = ArgumentCaptor.forClass(Hit.class);

        statsService.saveHit(dto);

        verify(hitRepository).save(hitCaptor.capture());
        Hit savedHit = hitCaptor.getValue();
        assertAll(
                () -> assertEquals("ewm-main-service", savedHit.getApp()),
                () -> assertEquals("/events", savedHit.getUri()),
                () -> assertEquals("127.0.0.1", savedHit.getIp()),
                () -> assertEquals(timestamp, savedHit.getTimestamp())
        );
    }

    @Test
    void getStatsShouldUseUniqueUriQueryWhenUrisAndUniquePresent() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 2, 0, 0);
        List<String> uris = List.of("/events/1", "/events/2");
        List<ViewStatsDto> expected = List.of(new ViewStatsDto("ewm-main-service", "/events/1", 1L));

        when(hitRepository.findUniqueStatsByUris(start, end, uris)).thenReturn(expected);

        List<ViewStatsDto> actual = statsService.getStats(start, end, uris, true);

        assertEquals(expected, actual);
        verify(hitRepository).findUniqueStatsByUris(start, end, uris);
    }

    @Test
    void getStatsShouldThrowWhenStartAfterEnd() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 2, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 1, 0, 0);

        InvalidDateRangeException exception = assertThrows(
                InvalidDateRangeException.class,
                () -> statsService.getStats(start, end, List.of(), false)
        );

        assertEquals("Дата начала не может быть позже даты окончания", exception.getMessage());
    }
}
