package com.pranta.ticketing.event.api.dto;

import com.pranta.ticketing.event.infrastructure.EventWithVenueProjection;
import java.time.Instant;
import java.util.UUID;

/** What the API returns for one row of the events list. */
public record EventSummaryResponse(
    UUID id, String title, Instant startsAt, String venueName, String venueCity, String category) {

  public static EventSummaryResponse from(EventWithVenueProjection p) {
    return new EventSummaryResponse(
        p.id(), p.title(), p.startsAt(), p.venueName(), p.venueCity(), p.category());
  }
}
