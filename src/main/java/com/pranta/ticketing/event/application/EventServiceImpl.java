package com.pranta.ticketing.event.application;

import com.pranta.ticketing.common.exception.exceptions.InvalidRequestException;
import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.event.api.dto.CreateEventRequest;
import com.pranta.ticketing.event.api.dto.EventAvailabilityResponse;
import com.pranta.ticketing.event.api.dto.EventResponse;
import com.pranta.ticketing.event.api.dto.EventSearchRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsResponse;
import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.api.dto.UpdateEventRequest;
import com.pranta.ticketing.event.domain.Event;
import com.pranta.ticketing.event.domain.EventSeatStatus;
import com.pranta.ticketing.event.domain.Venue;
import com.pranta.ticketing.event.infrastructure.EventRepository;
import com.pranta.ticketing.event.infrastructure.EventSeatAvailabilityProjection;
import com.pranta.ticketing.event.infrastructure.EventSeatProjection;
import com.pranta.ticketing.event.infrastructure.EventSeatRepository;
import com.pranta.ticketing.event.infrastructure.VenueRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventServiceImpl implements EventService {

  private final EventRepository events;
  private final EventSeatRepository eventSeats;
  private final VenueRepository venues;

  public EventServiceImpl(
      EventRepository events, EventSeatRepository eventSeats, VenueRepository venues) {
    this.events = events;
    this.eventSeats = eventSeats;
    this.venues = venues;
  }

  @Override
  @Transactional
  public EventResponse createEvent(CreateEventRequest request) {
    validateEventTimes(request.startsAt(), request.endsAt());
    Venue venue = findVenueOrThrow(request.venueId());

    Event event =
        new Event(
            venue,
            request.title().trim(),
            request.description(),
            request.category().trim(),
            request.startsAt(),
            request.endsAt(),
            request.saleStartsAt());

    return EventResponse.from(events.save(event));
  }

  @Override
  @Transactional
  public EventResponse updateEvent(UUID id, UpdateEventRequest request) {
    validateEventTimes(request.startsAt(), request.endsAt());
    Event event =
        events
            .findById(id)
            .orElseThrow(
                () -> new ResourceNotFoundException("Event with id: " + id + " not found"));
    Venue venue = findVenueOrThrow(request.venueId());

    event.update(
        venue,
        request.title().trim(),
        request.description(),
        request.category().trim(),
        request.startsAt(),
        request.endsAt(),
        request.saleStartsAt(),
        request.status());

    return EventResponse.from(events.save(event));
  }

  @Override
  @Transactional
  public void deleteEvent(UUID id) {
    if (!events.existsById(id)) {
      throw new ResourceNotFoundException("Event with id: " + id + " not found");
    }
    events.deleteById(id);
  }

  private Venue findVenueOrThrow(UUID venueId) {
    return venues
        .findById(venueId)
        .orElseThrow(
            () -> new ResourceNotFoundException("Venue with id: " + venueId + " not found"));
  }

  private void validateEventTimes(Instant startsAt, Instant endsAt) {
    if (endsAt != null && endsAt.isBefore(startsAt)) {
      throw new InvalidRequestException("Event end time must not be before start time");
    }
  }

  @Override
  @Transactional(readOnly = true)
  public Page<EventSummaryResponse> search(EventSearchRequest request, Pageable pageable) {
    return events
        .search(request.category(), request.from(), request.to(), pageable)
        .map(EventSummaryResponse::from);
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<EventSummaryResponse> getEventById(UUID id) {
    return events.findProjectionById(id).map(EventSummaryResponse::from);
  }

  @Override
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

  @Override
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
