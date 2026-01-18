package com.teleport.smartload.exception;

import com.teleport.smartload.controller.LoadOptimizerController;
import com.teleport.smartload.service.LoadOptimizerService;
import com.teleport.smartload.model.ErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@WebFluxTest(controllers = LoadOptimizerController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private LoadOptimizerService loadOptimizerService;

    @org.springframework.boot.test.context.TestConfiguration
    static class TestConfig {
        @org.springframework.context.annotation.Bean
        public io.micrometer.core.instrument.MeterRegistry meterRegistry() {
            return new io.micrometer.core.instrument.simple.SimpleMeterRegistry();
        }
    }

    @Test
    @DisplayName("Should return 400 Bad Request when BadRequestException is thrown")
    void handleBadRequest() {
        when(loadOptimizerService.optimize(any()))
                .thenThrow(new BadRequestException("Invalid order data"));

        webTestClient.post()
                .uri("/api/v1/load-optimizer/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}") 
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody(ErrorResponse.class)
                .consumeWith(result -> {
                    ErrorResponse response = result.getResponseBody();
                    assert response != null;
                    assert response.message().equals("Invalid order data");
                    assert response.status() == 400;
                    assert response.error().equals("Bad Request");
                });
    }

    @Test
    @DisplayName("Should return 413 Payload Too Large when specific exception is thrown")
    void handlePayloadTooLarge() {
        when(loadOptimizerService.optimize(any()))
                .thenThrow(new PayloadTooLargeException("Too many orders"));

        webTestClient.post()
                .uri("/api/v1/load-optimizer/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().isEqualTo(413) 
                .expectBody()
                .jsonPath("$.message").isEqualTo("Too many orders")
                .jsonPath("$.status").isEqualTo(413);
    }

    @Test
    @DisplayName("Should return 500 Internal Server Error for unhandled exceptions")
    void handleGenericException() {
        when(loadOptimizerService.optimize(any()))
                .thenThrow(new RuntimeException("Database down"));

        webTestClient.post()
                .uri("/api/v1/load-optimizer/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.error").isEqualTo("Internal Server Error");
    }
}