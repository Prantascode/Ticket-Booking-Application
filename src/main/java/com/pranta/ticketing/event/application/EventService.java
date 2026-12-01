package com.pranta.ticketing.event.application;

import com.pranta.ticketing.event.api.dto.EventSearchRequest;
import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.infrastructure.EventRepository;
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
  public Page<EventSummaryResponse> search(EventSearchRequest request, Pageable pageable) {
    return events
        .search(request.category(), request.from(), request.to(), pageable)
        .map(EventSummaryResponse::from);
  }

  @Transactional(readOnly = true)
  public Optional<EventSummaryResponse> getEventById(UUID id) {
    return events.findProjectionById(id).map(EventSummaryResponse::from);
  }
}
