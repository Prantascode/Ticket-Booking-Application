package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.Event;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, UUID> {

  @Query(
      value =
          """
          select new com.pranta.ticketing.event.infrastructure.EventWithVenueProjection(
              e.id, e.title, e.startsAt, v.name, v.city, e.category)
          from Event e
          join e.venue v
          where (cast(:category as string) is null or e.category = :category)
            and (cast(:from as timestamp) is null or e.startsAt >= :from)
            and (cast(:to as timestamp) is null or e.startsAt <= :to)
          """,
      countQuery =
          """
          select count(e)
          from Event e
          where (cast(:category as string) is null or e.category = :category)
            and (cast(:from as timestamp) is null or e.startsAt >= :from)
            and (cast(:to as timestamp) is null or e.startsAt <= :to)
          """)
  Page<EventWithVenueProjection> search(
      @Param("category") String category,
      @Param("from") Instant from,
      @Param("to") Instant to,
      Pageable pageable);

  @Query(
      """
      select new com.pranta.ticketing.event.infrastructure.EventWithVenueProjection(
          e.id, e.title, e.startsAt, v.name, v.city, e.category)
      from Event e
      join e.venue v
      where e.id = :id
      """)
  Optional<EventWithVenueProjection> findProjectionById(@Param("id") UUID id);
}
