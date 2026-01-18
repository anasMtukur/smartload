package com.teleport.smartload.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.teleport.smartload.model.OptimizeRequest;
import com.teleport.smartload.model.OptimizeResponse;
import com.teleport.smartload.service.LoadOptimizerService;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/load-optimizer")
public class LoadOptimizerController {

    private final LoadOptimizerService service;

    public LoadOptimizerController(LoadOptimizerService service) {
        this.service = service;
    }

    @PostMapping("/optimize")
    public Mono<ResponseEntity<OptimizeResponse>> optimize(@RequestBody OptimizeRequest request) {
        /* return request
                .map(service::optimize)
                .map(ResponseEntity::ok); */
        return Mono.fromCallable(() -> {
            return service.optimize(request);
        })
        .map(response -> ResponseEntity.ok(response))
        .onErrorResume(e -> Mono.error(e));
    }
}
