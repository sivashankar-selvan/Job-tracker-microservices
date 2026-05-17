package com.jobtracker.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r.path("/api/users/**")
                        .filters(f -> f.circuitBreaker(c -> c
                                .setName("userServiceCB")
                                .setFallbackUri("forward:/fallback/user")))
                        .uri("lb://user-service"))
                .route("job-service", r -> r.path("/api/jobs/**")
                        .filters(f -> f.circuitBreaker(c -> c
                                .setName("jobServiceCB")
                                .setFallbackUri("forward:/fallback/job")))
                        .uri("lb://job-service"))
                .route("stats-service", r -> r.path("/api/stats/**")
                        .filters(f -> f.circuitBreaker(c -> c
                                .setName("jobServiceCB")
                                .setFallbackUri("forward:/fallback/job")))
                        .uri("lb://job-service"))
                .build();
    }
}
