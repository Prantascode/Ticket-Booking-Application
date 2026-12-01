package com.pranta.ticketing.event.api.dto;

import com.pranta.ticketing.event.infrastructure.EventSeatAvailabilityProjection;
import java.util.List;
import java.util.UUID;

/** Seat availability summary for an event, with counts per section. */
public record EventAvailabilityResponse(
    UUID eventId, long totalAvailable, List<SectionAvailability> sections) {

  public record SectionAvailability(
      String section, long available, long held, long booked, long total) {

    public static SectionAvailability from(EventSeatAvailabilityProjection p) {
      return new SectionAvailability(p.section(), p.available(), p.held(), p.booked(), p.total());
    }
  }

  public static EventAvailabilityResponse from(
      UUID eventId, List<EventSeatAvailabilityProjection> projections) {
    List<SectionAvailability> sections =
        projections.stream().map(SectionAvailability::from).toList();
    long totalAvailable = sections.stream().mapToLong(section -> section.available()).sum();
    return new EventAvailabilityResponse(eventId, totalAvailable, sections);
  }
}
