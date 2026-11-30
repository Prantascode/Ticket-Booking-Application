package com.pranta.ticketing.event.infrastructure;

import java.time.Instant;
import java.util.UUID;

public record EventWithVenueProjection(
    UUID id, String title, Instant startsAt, String venueName, String venueCity, String category) {}
