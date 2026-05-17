package com.jobtracker.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/user")
    public Mono<ResponseEntity<Map<String, Object>>> userFallback() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", 503);
        response.put("message", "User Service is temporarily unavailable. Please try again later.");
        response.put("timestamp", LocalDateTime.now().toString());

        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response));
    }

    @GetMapping("/job")
    public Mono<ResponseEntity<Map<String, Object>>> jobFallback() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", 503);
        response.put("message", "Job Service is temporarily unavailable. Please try again later.");
        response.put("timestamp", LocalDateTime.now().toString());

        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response));
    }
}
