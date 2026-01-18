package com.teleport.smartload.filter;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RequestTimingFilterTest {

    private MeterRegistry registry;
    private RequestTimingFilter filter;
    private WebFilterChain filterChain;

    @BeforeEach
    void setUp() {
        // Use SimpleMeterRegistry to inspect recorded metrics easily
        registry = new SimpleMeterRegistry();
        filter = new RequestTimingFilter(registry);
        filterChain = mock(WebFilterChain.class);
    }

    @Test
    @DisplayName("Should record request duration metric with correct tags")
    void testFilterRecordsMetrics() {
        // Arrange: Setup mock exchange and chain
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/optimize")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        
        // Simulate the chain processing successfully
        when(filterChain.filter(any())).thenReturn(Mono.empty());

        // Act: Execute the filter
        Mono<Void> result = filter.filter(exchange, filterChain);

        // Assert: Use StepVerifier to ensure the Mono completes
        StepVerifier.create(result)
                .verifyComplete();

        // Verify: Check the MeterRegistry for the custom timer
        Timer timer = registry.find("http.server.requests.custom")
                .tag("method", "GET")
                .tag("path", "/api/v1/optimize")
                .timer();

        assertThat(timer).isNotNull();
        assertThat(timer.count()).isEqualTo(1L);
        assertThat(timer.totalTime(TimeUnit.NANOSECONDS)).isGreaterThan(0);
    }

    @Test
    @DisplayName("Should still record metrics if the chain returns an error")
    void testFilterRecordsMetricsOnError() {
        // Arrange
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/optimize").build());
        when(filterChain.filter(any())).thenReturn(Mono.error(new RuntimeException("Chain Failure")));

        // Act
        Mono<Void> result = filter.filter(exchange, filterChain);

        // Assert
        StepVerifier.create(result)
                .expectError(RuntimeException.class)
                .verify();

        // Verify: Metrics should be recorded despite the failure (thanks to doFinally)
        Timer timer = registry.find("http.server.requests.custom")
                .tag("method", "POST")
                .timer();

        assertThat(timer).isNotNull();
        assertThat(timer.count()).isEqualTo(1L);
    }
}