package ru.practicum.stats.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.practicum.stats.dto.EndpointHitDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class StatsClientTest {
    private StatsClient statsClient;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.setUriTemplateHandler(new DefaultUriBuilderFactory("http://stats-server:9090"));
        mockServer = MockRestServiceServer.createServer(restTemplate);
        statsClient = new StatsClient(restTemplate);
    }

    @Test
    void hitShouldSendPostRequest() {
        String expectedBody = "{\"app\":\"ewm-main-service\",\"uri\":\"/events/1\","
                + "\"ip\":\"127.0.0.1\",\"timestamp\":\"2026-01-01 10:00:00\"}";
        EndpointHitDto hit = new EndpointHitDto(
                null,
                "ewm-main-service",
                "/events/1",
                "127.0.0.1",
                "2026-01-01 10:00:00"
        );

        mockServer.expect(requestTo("http://stats-server:9090/hit"))
                .andExpect(method(POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json(expectedBody))
                .andRespond(withSuccess());

        ResponseEntity<Object> response = statsClient.hit(hit);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        mockServer.verify();
    }

    @Test
    void getStatsShouldReturnResponseBody() {
        String responseBody = "[{\"app\":\"ewm-main-service\",\"uri\":\"/events/1\",\"hits\":5}]";

        mockServer.expect(requestTo("http://stats-server:9090/stats?start=2026-01-01%2000:00:00"
                        + "&end=2026-01-02%2000:00:00&unique=true&uris=/events/1&uris=/events/2"))
                .andExpect(method(GET))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = statsClient.getStats(
                LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 2, 0, 0),
                List.of("/events/1", "/events/2"),
                true
        );

        assertAll(
                () -> assertEquals(HttpStatus.OK, response.getStatusCode()),
                () -> assertInstanceOf(List.class, response.getBody())
        );
        mockServer.verify();
    }
}
