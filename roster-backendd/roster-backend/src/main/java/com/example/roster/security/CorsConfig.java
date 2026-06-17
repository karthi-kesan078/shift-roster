package com.example.roster.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import org.springframework.web.filter.CorsFilter;

import java.util.List;

//@Configuration
public class CorsConfig {

//    @Bean
    public CorsFilter corsFilter() {

        CorsConfiguration config =
            new CorsConfiguration();

        config.setAllowCredentials(true);

        config.setAllowedOrigins(
            List.of(
                "http://localhost:3000",
                "http://localhost:5172",
                "https://localhost:5172",
                "http://10.43.83.42:3000",
                "https://10.43.83.42:5172"
            )
        );

        config.setAllowedHeaders(
            List.of("*")
        );

        config.setAllowedMethods(
            List.of("*")
        );

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
            "/**",
            config
        );

        return new CorsFilter(source);
    }
}
