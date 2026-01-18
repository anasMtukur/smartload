package com.teleport.smartload.exception;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.teleport.smartload.model.ErrorResponse;

import reactor.core.publisher.Mono;

import java.time.Instant;

@RestControllerAdvice
@Order(-2)
public class GlobalExceptionHandler {

    @ExceptionHandler(BadRequestException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleBadRequest(
            BadRequestException ex,
            ServerHttpRequest request
    ) {
        return Mono.just(build(HttpStatus.BAD_REQUEST, ex, request));
    }

    @ExceptionHandler(PayloadTooLargeException.class)
    public Mono<ResponseEntity<ErrorResponse>> handlePayloadTooLarge(
            PayloadTooLargeException ex,
            ServerHttpRequest request
    ) {
        return Mono.just(build(HttpStatus.CONTENT_TOO_LARGE, ex, request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleIllegalArgument(
            IllegalArgumentException ex,
            ServerHttpRequest request
    ) {
        return Mono.just(build(HttpStatus.BAD_REQUEST, ex, request));
    }

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorResponse>> handleGeneric(
            Exception ex,
            ServerHttpRequest request
    ) {
        return Mono.just(build(HttpStatus.INTERNAL_SERVER_ERROR, ex, request));
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatus status,
            Exception ex,
            ServerHttpRequest request
    ) {
        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                ex.getMessage(),
                request.getPath().value()
        );

        return ResponseEntity.status(status).body(body);
    }
}

