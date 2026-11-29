package com.pranta.ticketing.event.infrastructure;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.pranta.ticketing.event.domain.EventSeat;

public interface EventSeatRepository extends JpaRepository<EventSeat, UUID> {
    long countByEventId(UUID eventId);
}
