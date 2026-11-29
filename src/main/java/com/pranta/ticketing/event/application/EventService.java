package com.pranta.ticketing.event.application;

import com.pranta.ticketing.event.domain.Event;
import com.pranta.ticketing.event.infrastructure.EventRepository;
import com.pranta.ticketing.event.infrastructure.EventSeatRepository;
import com.pranta.ticketing.event.infrastructure.EventWithVenueProjection;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

  private EventRepository events;

  public EventService(EventRepository eventRepository, EventSeatRepository eventSeatRepository) {
    this.events = eventRepository;
  }

  @Transactional(readOnly = true)
  public List<EventWithVenueProjection> listNaive() {
    return events.findAll().stream().map(this::toProjection).toList();
  }

  @Transactional(readOnly = true)
  public List<EventWithVenueProjection> listWithProjection() {
    return events.findAllWithVenue();
  }

  private EventWithVenueProjection toProjection(Event e) {
    return new EventWithVenueProjection(
        e.getId(), e.getTitle(), e.getStartsAt(), e.getVenue().getName(), e.getVenue().getCity());
  }
}
