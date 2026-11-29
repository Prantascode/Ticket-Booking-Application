package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.Event;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EventRepository extends JpaRepository<Event, UUID> {
    @Query("""
            select new com.pranta.ticketing.event.infrastructure.EventWithVenueProjection(
                e.id, e.title, e.startsAt, v.name, v.city)
            from Event e
            join e.venue v
            order by e.startsAt
            """)
    List<EventWithVenueProjection> findAllWithVenue();
}
