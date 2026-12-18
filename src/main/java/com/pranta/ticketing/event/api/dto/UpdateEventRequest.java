package com.pranta.ticketing.event.api.dto;

import com.pranta.ticketing.event.domain.EventStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record UpdateEventRequest(
    @NotNull(message = "Venue id is required") UUID venueId,
    @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,
    String description,
    @NotBlank(message = "Category is required")
        @Size(max = 50, message = "Category must be at most 50 characters")
        String category,
    @NotNull(message = "Start time is required") Instant startsAt,
    Instant endsAt,
    @NotNull(message = "Sale start time is required") Instant saleStartsAt,
    EventStatus status) {}
