package com.pranta.ticketing.event.application;

import com.pranta.ticketing.event.infrastructure.EventRepository;
import com.pranta.ticketing.event.infrastructure.EventWithVenueProjection;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

  private final EventRepository events;

  public EventService(EventRepository events) {
    this.events = events;
  }

  @Transactional(readOnly = true)
  public Page<EventWithVenueProjection> search(
      String category, Instant from, Instant to, Pageable pageable) {
    return events.search(category, from, to, pageable);
  }

  @Transactional(readOnly = true)
  public Optional<EventWithVenueProjection> getEventById(UUID id) {
    return events.findProjectionById(id);
  }
}
