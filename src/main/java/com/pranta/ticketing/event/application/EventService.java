package com.pranta.ticketing.event.application;

import com.pranta.ticketing.event.api.dto.EventAvailabilityResponse;
import com.pranta.ticketing.event.api.dto.EventSearchRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsResponse;
import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.domain.EventSeatStatus;
import com.pranta.ticketing.event.infrastructure.EventRepository;
import com.pranta.ticketing.event.infrastructure.EventSeatAvailabilityProjection;
import com.pranta.ticketing.event.infrastructure.EventSeatProjection;
import com.pranta.ticketing.event.infrastructure.EventSeatRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

  private final EventRepository events;
  private final EventSeatRepository eventSeats;

  public EventService(EventRepository events, EventSeatRepository eventSeats) {
    this.events = events;
    this.eventSeats = eventSeats;
  }

  @Transactional(readOnly = true)
  public Page<EventSummaryResponse> search(EventSearchRequest request, Pageable pageable) {
    return events
        .search(request.category(), request.from(), request.to(), pageable)
        .map(EventSummaryResponse::from);
  }

  @Transactional(readOnly = true)
  public Optional<EventSummaryResponse> getEventById(UUID id) {
    return events.findProjectionById(id).map(EventSummaryResponse::from);
  }

  @Transactional(readOnly = true)
  public Optional<EventSeatsResponse> getEventSeats(UUID eventId, EventSeatsRequest request) {
    if (!events.existsById(eventId)) {
      return Optional.empty();
    }

    String section =
        (request == null || request.section() == null || request.section().isBlank())
            ? null
            : request.section().trim();
    EventSeatStatus status = request == null ? null : request.status();

    List<EventSeatProjection> projections = eventSeats.findSeatsByEventId(eventId, section, status);
    return Optional.of(EventSeatsResponse.from(eventId, projections));
  }

  @Transactional(readOnly = true)
  public Optional<EventAvailabilityResponse> getEventAvailability(UUID eventId) {
    if (!events.existsById(eventId)) {
      return Optional.empty();
    }

    List<EventSeatAvailabilityProjection> projections =
        eventSeats.findAvailabilityByEventId(eventId);
    return Optional.of(EventAvailabilityResponse.from(eventId, projections));
  }
}
