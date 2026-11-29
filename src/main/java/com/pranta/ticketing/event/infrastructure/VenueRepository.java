package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.Venue;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, UUID> {}
