package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.Seat;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, UUID> {}
