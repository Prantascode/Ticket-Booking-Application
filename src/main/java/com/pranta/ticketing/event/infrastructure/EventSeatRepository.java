package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.EventSeat;
import com.pranta.ticketing.event.domain.EventSeatStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventSeatRepository extends JpaRepository<EventSeat, UUID> {
  long countByEventId(UUID eventId);

  @Query(
      """
      select new com.pranta.ticketing.event.infrastructure.EventSeatProjection(
          es.id, s.id, s.section, s.rowLabel, s.seatNumber, es.priceCents, es.status)
      from EventSeat es
      join es.seat s
      where es.event.id = :eventId
        and (cast(:section as string) is null or s.section = :section)
        and (:status is null or es.status = :status)
      order by s.section asc, s.rowLabel asc, s.seatNumber asc
      """)
  List<EventSeatProjection> findSeatsByEventId(
      @Param("eventId") UUID eventId,
      @Param("section") String section,
      @Param("status") EventSeatStatus status);

  @Query(
      """
      select new com.pranta.ticketing.event.infrastructure.EventSeatAvailabilityProjection(
          s.section,
          coalesce(sum(case when es.status = com.pranta.ticketing.event.domain.EventSeatStatus.AVAILABLE then 1L else 0L end), 0L),
          coalesce(sum(case when es.status = com.pranta.ticketing.event.domain.EventSeatStatus.HELD then 1L else 0L end), 0L),
          coalesce(sum(case when es.status = com.pranta.ticketing.event.domain.EventSeatStatus.BOOKED then 1L else 0L end), 0L),
          count(es))
      from EventSeat es
      join es.seat s
      where es.event.id = :eventId
      group by s.section
      order by s.section asc
      """)
  List<EventSeatAvailabilityProjection> findAvailabilityByEventId(@Param("eventId") UUID eventId);
}
