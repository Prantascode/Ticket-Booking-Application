package com.pranta.ticketing.event.api;

import com.pranta.ticketing.event.api.dto.EventSummaryResponse;
import com.pranta.ticketing.event.application.EventService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventController {

  private final EventService service;

  public EventController(EventService service) {
    this.service = service;
  }

  @GetMapping("/naive")
  public List<EventSummaryResponse> naive() {
    return service.listNaive().stream().map(EventSummaryResponse::from).toList();
  }

  @GetMapping
  public List<EventSummaryResponse> list() {
    return service.listWithProjection().stream().map(EventSummaryResponse::from).toList();
  }
}
