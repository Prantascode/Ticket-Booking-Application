package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.EventSeatStatus;
import java.util.UUID;

public record EventSeatProjection(
    UUID id,
    UUID seatId,
    String section,
    String rowLabel,
    int seatNumber,
    long priceCents,
    EventSeatStatus status) {}
