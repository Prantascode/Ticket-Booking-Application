package com.pranta.ticketing.event.api;

import com.pranta.ticketing.common.api.PagedResponse;
import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.application.EventService;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

  @GetMapping("/{id}")
  public ResponseEntity<EventSummaryResponse> getEventById(@PathVariable UUID id) {
    return service
        .getEventById(id)
        .map(event -> ResponseEntity.ok(EventSummaryResponse.from(event)))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  @GetMapping
  public ResponseEntity<?> listOfEvents(
      @RequestParam(required = false) String category,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant to,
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

    Page<EventSummaryResponse> page =
        service.search(category, from, to, pageable).map(EventSummaryResponse::from);
    return ResponseEntity.ok(PagedResponse.from(page));
  }
}
