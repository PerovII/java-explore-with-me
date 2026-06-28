package ru.practicum.stats.server.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.stats.dto.EndpointHitDto;
import ru.practicum.stats.dto.ViewStatsDto;
import ru.practicum.stats.server.service.StatsService;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatsController.class)
class StatsControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StatsService statsService;

    @Test
    void hitShouldReturnCreated() throws Exception {
        String body = "{\"app\":\"ewm-main-service\",\"uri\":\"/events\","
                + "\"ip\":\"127.0.0.1\",\"timestamp\":\"2026-01-01 10:00:00\"}";

        mockMvc.perform(post("/hit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        verify(statsService).saveHit(any(EndpointHitDto.class));
    }

    @Test
    void hitShouldReturnValidationMessageWhenAppIsBlank() throws Exception {
        String body = "{\"app\":\"\",\"uri\":\"/events\","
                + "\"ip\":\"127.0.0.1\",\"timestamp\":\"2026-01-01 10:00:00\"}";

        mockMvc.perform(post("/hit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Название приложения не должно быть пустым"));
    }

    @Test
    void getStatsShouldReturnStats() throws Exception {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 2, 0, 0);

        when(statsService.getStats(eq(start), eq(end), eq(List.of("/events")), eq(true)))
                .thenReturn(List.of(new ViewStatsDto("ewm-main-service", "/events", 2L)));

        mockMvc.perform(get("/stats")
                        .param("start", "2026-01-01 00:00:00")
                        .param("end", "2026-01-02 00:00:00")
                        .param("uris", "/events")
                        .param("unique", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].app").value("ewm-main-service"))
                .andExpect(jsonPath("$[0].uri").value("/events"))
                .andExpect(jsonPath("$[0].hits").value(2));
    }
}
