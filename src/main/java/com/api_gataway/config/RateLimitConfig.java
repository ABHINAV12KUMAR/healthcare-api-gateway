package com.api_gataway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimitConfig {

    // IP-based rate limiter

    @Bean
    @Primary
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            String ip =exchange
                    .getRequest()
                    .getRemoteAddress()!=null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    :"unknown";
            return Mono.just(ip);
        };
    }
    // User - based rate Limiting (Using Jwt username)
    @Bean
    public KeyResolver usekeyResolver(){
        return exchange -> {
            String username = exchange
                    .getRequest()
                    .getHeaders()
                    .getFirst("username");
            return Mono.just(username!=null?username:"anonymous");
        };
    }

    // API key-based rate limiting
    @Bean
    public KeyResolver apiKeyResolver() {
        return exchange -> {
            String apiKey = exchange.getRequest().getHeaders().getFirst("X-API-Key");
            return Mono.just(apiKey != null ? apiKey : "anonymous");
        };
    }

}
