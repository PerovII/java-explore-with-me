package ru.practicum.stats.server;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.stats.server.repository.HitRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.url=jdbc:h2:mem:stats;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always"
})
class StatsIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HitRepository hitRepository;

    @BeforeEach
    void setUp() {
        hitRepository.deleteAll();
    }

    @Test
    void shouldSaveHitsAndReturnStats() throws Exception {
        saveHit("ewm-main-service", "/events/1", "127.0.0.1", "2026-01-01 10:00:00");
        saveHit("ewm-main-service", "/events/1", "127.0.0.2", "2026-01-01 10:01:00");
        saveHit("ewm-main-service", "/events/2", "127.0.0.3", "2026-01-01 10:02:00");

        mockMvc.perform(get("/stats")
                        .param("start", "2026-01-01 00:00:00")
                        .param("end", "2026-01-02 00:00:00")
                        .param("uris", "/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].app").value("ewm-main-service"))
                .andExpect(jsonPath("$[0].uri").value("/events/1"))
                .andExpect(jsonPath("$[0].hits").value(2));
    }

    @Test
    void shouldCountOnlyUniqueIpWhenUniqueIsTrue() throws Exception {
        saveHit("ewm-main-service", "/events/1", "127.0.0.1", "2026-01-01 10:00:00");
        saveHit("ewm-main-service", "/events/1", "127.0.0.1", "2026-01-01 10:01:00");

        mockMvc.perform(get("/stats")
                        .param("start", "2026-01-01 00:00:00")
                        .param("end", "2026-01-02 00:00:00")
                        .param("uris", "/events/1")
                        .param("unique", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hits").value(1));
    }

    private void saveHit(String app, String uri, String ip, String timestamp) throws Exception {
        String body = String.format(
                "{\"app\":\"%s\",\"uri\":\"%s\",\"ip\":\"%s\",\"timestamp\":\"%s\"}",
                app,
                uri,
                ip,
                timestamp
        );

        mockMvc.perform(post("/hit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}
