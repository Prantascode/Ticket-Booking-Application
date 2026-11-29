package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.Event;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, UUID> {}
