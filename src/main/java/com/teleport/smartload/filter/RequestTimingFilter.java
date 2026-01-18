package com.teleport.smartload.filter;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.concurrent.TimeUnit;

@Component
public class RequestTimingFilter implements WebFilter {

    private final MeterRegistry registry;

    public RequestTimingFilter(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.nanoTime();

        return chain.filter(exchange)
                .doFinally(signal -> {
                    long duration = System.nanoTime() - start;

                    Timer.builder("http.server.requests.custom")
                            .tag("method", exchange.getRequest().getMethod().name())
                            .tag("path", exchange.getRequest().getPath().value())
                            .register(registry)
                            .record(duration, TimeUnit.NANOSECONDS);
                });
    }
}
