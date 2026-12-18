package com.pranta.ticketing.event.api.dto;

import com.pranta.ticketing.event.domain.Event;
import com.pranta.ticketing.event.domain.EventStatus;
import java.time.Instant;
import java.util.UUID;

public record EventResponse(
    UUID id,
    UUID venueId,
    String venueName,
    String venueCity,
    String title,
    String description,
    String category,
    Instant startsAt,
    Instant endsAt,
    Instant saleStartsAt,
    EventStatus status,
    Instant createdAt) {

  public static EventResponse from(Event event) {
    return new EventResponse(
        event.getId(),
        event.getVenue().getId(),
        event.getVenue().getName(),
        event.getVenue().getCity(),
        event.getTitle(),
        event.getDescription(),
        event.getCategory(),
        event.getStartsAt(),
        event.getEndsAt(),
        event.getSaleStartsAt(),
        event.getStatus(),
        event.getCreatedAt());
  }
}
