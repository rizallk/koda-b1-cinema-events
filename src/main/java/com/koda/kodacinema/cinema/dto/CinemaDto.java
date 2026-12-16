package com.koda.kodacinema.cinema.dto;

import java.time.OffsetDateTime;

import com.koda.kodacinema.cinema.model.Cinema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class CinemaDto {

    private CinemaDto() {
    }

    public record CreateRequest(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 100) String city,
            @NotBlank String address,
            @Size(max = 30) String phone) {
    }

    public record UpdateRequest(
            @NotBlank @Size(max = 50) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 100) String city,
            @NotBlank String address,
            @Size(max = 30) String phone) {
    }

    public record StatusRequest(
            @NotNull Boolean isActive) {
    }

    public record Response(
            Long id,
            String code,
            String name,
            String city,
            String address,
            String phone,
            Boolean isActive,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt) {
        public static Response from(Cinema cinema) {
            return new Response(
                    cinema.getId(),
                    cinema.getCode(),
                    cinema.getName(),
                    cinema.getCity(),
                    cinema.getAddress(),
                    cinema.getPhone(),
                    cinema.getIsActive(),
                    cinema.getCreatedAt(),
                    cinema.getUpdatedAt());
        }
    }
}