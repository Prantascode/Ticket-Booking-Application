package com.pranta.ticketing.event.api;

import com.pranta.ticketing.common.api.PagedResponse;
import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.event.api.dto.CreateEventRequest;
import com.pranta.ticketing.event.api.dto.EventAvailabilityResponse;
import com.pranta.ticketing.event.api.dto.EventResponse;
import com.pranta.ticketing.event.api.dto.EventSearchRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsResponse;
import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.api.dto.UpdateEventRequest;
import com.pranta.ticketing.event.application.EventService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventController {

  private static final Set<String> SORTABLE_EVENT_FIELDS =
      Set.of(
          "id",
          "title",
          "description",
          "category",
          "startsAt",
          "endsAt",
          "saleStartsAt",
          "status",
          "createdAt");

  private final EventService service;

  public EventController(EventService service) {
    this.service = service;
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @PostMapping
  public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody CreateEventRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(service.createEvent(request));
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @PutMapping("/{id}")
  public ResponseEntity<EventResponse> updateEvent(
      @PathVariable UUID id, @Valid @RequestBody UpdateEventRequest request) {
    return ResponseEntity.ok(service.updateEvent(id, request));
  }

  @PreAuthorize("hasAuthority('ROLE_ADMIN')")
  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteEvent(@PathVariable UUID id) {
    service.deleteEvent(id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}")
  public ResponseEntity<EventSummaryResponse> getEventById(@PathVariable UUID id) {
    return service
        .getEventById(id)
        .map(ResponseEntity::ok)
        .orElseThrow(() -> new ResourceNotFoundException("Event with id: " + id + " not found"));
  }

  @GetMapping("/{id}/seats")
  public ResponseEntity<EventSeatsResponse> getEventSeats(
      @PathVariable UUID id, @ModelAttribute EventSeatsRequest request) {
    return service
        .getEventSeats(id, request)
        .map(ResponseEntity::ok)
        .orElseThrow(() -> new ResourceNotFoundException("Event with id: " + id + " not found"));
  }

  @GetMapping("/{id}/availability")
  public ResponseEntity<EventAvailabilityResponse> getEventAvailability(@PathVariable UUID id) {
    return service
        .getEventAvailability(id)
        .map(ResponseEntity::ok)
        .orElseThrow(() -> new ResourceNotFoundException("Event with id: " + id + " not found"));
  }

  @GetMapping
  public ResponseEntity<?> listOfEvents(
      @ModelAttribute EventSearchRequest request,
      @PageableDefault(
              size = 20,
              sort = {"startsAt", "id"})
          Pageable pageable) {

    String badField =
        pageable.getSort().stream()
            .map(order -> order.getProperty())
            .filter(prop -> !SORTABLE_EVENT_FIELDS.contains(prop))
            .findFirst()
            .orElse(null);

    if (badField != null) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST)
          .body(
              Map.of(
                  "error",
                  "Unsupported sort field: " + badField,
                  "allowed",
                  SORTABLE_EVENT_FIELDS));
    }

    Page<EventSummaryResponse> page = service.search(request, pageable);
    return ResponseEntity.ok(PagedResponse.from(page));
  }
}
