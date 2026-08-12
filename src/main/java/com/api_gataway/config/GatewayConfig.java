package com.api_gataway.config;

import com.api_gataway.filter.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

@Configuration
public class GatewayConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${services.command-service}")
    private String commandServiceUrl;

    @Value("${services.query-service}")
    private String queryServiceUrl;

    @Value("${services.notification-service}")
    private String notificationServiceUrl;

    public GatewayConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()

                .route("patient-command-service", r -> r
                        .path("/api/v1/patients/**")
                        .and()
                        .method(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE)
                        .filters(f -> f.filter(jwtAuthenticationFilter))
                        .uri(commandServiceUrl))

                .route("patient-query-service", r -> r
                        .path("/api/v1/patients/**")
                        .and()
                        .method(HttpMethod.GET)
                        .filters(f -> f.filter(jwtAuthenticationFilter))
                        .uri(queryServiceUrl))

                .route("notification-service", r -> r
                        .path("/api/v1/notify/**")
                        .filters(f -> f.filter(jwtAuthenticationFilter))
                        .uri(notificationServiceUrl))

                .build();
    }
}