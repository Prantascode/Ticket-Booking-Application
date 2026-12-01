package com.pranta.ticketing.event.infrastructure;

public record EventSeatAvailabilityProjection(
    String section, long available, long held, long booked, long total) {}
