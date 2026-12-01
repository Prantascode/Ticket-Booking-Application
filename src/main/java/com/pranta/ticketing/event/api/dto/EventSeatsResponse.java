package com.pranta.ticketing.event.api.dto;

import com.pranta.ticketing.event.domain.EventSeatStatus;
import com.pranta.ticketing.event.infrastructure.EventSeatProjection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Event seats grouped by section and row, with price and availability status. */
public record EventSeatsResponse(UUID eventId, List<SectionGroup> sections) {

  public record SectionGroup(String section, List<RowGroup> rows) {}

  public record RowGroup(String row, List<SeatInfo> seats) {}

  public record SeatInfo(
      UUID id, UUID seatId, int seatNumber, long priceCents, EventSeatStatus status) {}

  public static EventSeatsResponse from(UUID eventId, List<EventSeatProjection> projections) {
    Map<String, Map<String, List<SeatInfo>>> grouped = new LinkedHashMap<>();
    for (EventSeatProjection p : projections) {
      grouped
          .computeIfAbsent(p.section(), ignored -> new LinkedHashMap<>())
          .computeIfAbsent(p.rowLabel(), ignored -> new ArrayList<>())
          .add(new SeatInfo(p.id(), p.seatId(), p.seatNumber(), p.priceCents(), p.status()));
    }

    List<SectionGroup> sections =
        grouped.entrySet().stream()
            .map(sectionEntry ->
                new SectionGroup(
                    sectionEntry.getKey(),
                    sectionEntry.getValue().entrySet().stream()
                        .map(rowEntry -> new RowGroup(rowEntry.getKey(), rowEntry.getValue()))
                        .toList()))
            .toList();

    return new EventSeatsResponse(eventId, sections);
  }
}
