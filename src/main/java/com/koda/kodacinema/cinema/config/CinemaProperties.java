package com.koda.kodacinema.cinema.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Validated
@ConfigurationProperties(prefix = "kodacinema.pagination")
public record CinemaProperties(
    @Min(10) @Max(100) int maxPageSize) {
}