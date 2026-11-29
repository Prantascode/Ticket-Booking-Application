package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.EventSeat;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventSeatRepository extends JpaRepository<EventSeat, UUID> {
  long countByEventId(UUID eventId);
}
