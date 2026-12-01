package com.pranta.ticketing.event.api.dto;

import com.pranta.ticketing.event.domain.EventSeatStatus;

/** Optional query filters for listing seats of an event. */
public record EventSeatsRequest(String section, EventSeatStatus status) {}
