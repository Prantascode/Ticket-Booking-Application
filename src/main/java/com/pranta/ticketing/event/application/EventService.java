package com.pranta.ticketing.event.application;

import com.pranta.ticketing.event.api.dto.CreateEventRequest;
import com.pranta.ticketing.event.api.dto.EventAvailabilityResponse;
import com.pranta.ticketing.event.api.dto.EventResponse;
import com.pranta.ticketing.event.api.dto.EventSearchRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsResponse;
import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.api.dto.UpdateEventRequest;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EventService {

  EventResponse createEvent(CreateEventRequest request);

  EventResponse updateEvent(UUID id, UpdateEventRequest request);

  void deleteEvent(UUID id);

  Page<EventSummaryResponse> search(EventSearchRequest request, Pageable pageable);

  Optional<EventSummaryResponse> getEventById(UUID id);

  Optional<EventSeatsResponse> getEventSeats(UUID eventId, EventSeatsRequest request);

  Optional<EventAvailabilityResponse> getEventAvailability(UUID eventId);
}
