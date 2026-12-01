package com.pranta.ticketing.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pranta.ticketing.event.domain.Event;
import com.pranta.ticketing.event.domain.EventSeat;
import com.pranta.ticketing.event.domain.Seat;
import com.pranta.ticketing.event.domain.Venue;
import com.pranta.ticketing.event.infrastructure.EventRepository;
import com.pranta.ticketing.event.infrastructure.EventSeatRepository;
import com.pranta.ticketing.event.infrastructure.SeatRepository;
import com.pranta.ticketing.event.infrastructure.VenueRepository;
import com.pranta.ticketing.support.AbstractIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class EventSeatMapIntegrationTest extends AbstractIntegrationTest {

  private static final List<String> SECTIONS = List.of("VIP", "A", "B", "C", "D");
  private static final List<String> ROWS =
      List.of("A", "B", "C", "D", "E", "F", "G", "H", "I", "J");
  private static final int SEATS_PER_ROW = 10;

  @Autowired private MockMvc mockMvc;
  @Autowired private EntityManagerFactory entityManagerFactory;
  @Autowired private VenueRepository venueRepository;
  @Autowired private SeatRepository seatRepository;
  @Autowired private EventRepository eventRepository;
  @Autowired private EventSeatRepository eventSeatRepository;

  private UUID eventId;
  private Statistics statistics;

  @BeforeEach
  void setUp() {
    Venue venue = venueRepository.save(new Venue("Grand Arena", "Dhaka", "Demo address", 500));

    List<Seat> seats = new ArrayList<>(500);
    for (String section : SECTIONS) {
      for (String row : ROWS) {
        for (int number = 1; number <= SEATS_PER_ROW; number++) {
          seats.add(new Seat(venue, section, row, number));
        }
      }
    }
    List<Seat> savedSeats = seatRepository.saveAll(seats);

    Instant startsAt = Instant.now().plus(Duration.ofDays(7));
    Event event =
        eventRepository.save(
            new Event(
                venue,
                "500-Seat Concert",
                "Integration test event",
                "MUSIC",
                startsAt,
                startsAt.plus(Duration.ofHours(3)),
                Instant.now().minus(Duration.ofDays(1))));
    eventId = event.getId();

    List<EventSeat> eventSeats = new ArrayList<>(500);
    for (Seat seat : savedSeats) {
      eventSeats.add(
          new EventSeat(event, seat, "VIP".equals(seat.getSection()) ? 10_000L : 5_000L));
    }
    eventSeatRepository.saveAll(eventSeats);

    statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
  }

  @AfterEach
  void tearDown() {
    eventSeatRepository.deleteAllInBatch();
    eventRepository.deleteAllInBatch();
    seatRepository.deleteAllInBatch();
    venueRepository.deleteAllInBatch();
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void seatMapForEventWith500SeatsRunsInConstantNumberOfQueries() throws Exception {
    statistics.clear();

    mockMvc
        .perform(get("/api/events/{id}/seats", eventId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(eventId.toString()))
        .andExpect(jsonPath("$.sections.length()").value(5))
        .andExpect(jsonPath("$.sections[0].section").value("A"))
        .andExpect(jsonPath("$.sections[0].rows.length()").value(10))
        .andExpect(jsonPath("$.sections[0].rows[0].seats.length()").value(10))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].priceCents").value(5000))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].status").value("AVAILABLE"))
        .andExpect(jsonPath("$.sections[4].section").value("VIP"))
        .andExpect(jsonPath("$.sections[4].rows[0].seats[0].priceCents").value(10000));

    // 1 query for existsById + 1 join query for all 500 seats (no N+1)
    assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2);
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void availabilitySummaryForEventWith500SeatsRunsInConstantNumberOfQueries() throws Exception {
    statistics.clear();

    mockMvc
        .perform(get("/api/events/{id}/availability", eventId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(eventId.toString()))
        .andExpect(jsonPath("$.totalAvailable").value(500))
        .andExpect(jsonPath("$.sections.length()").value(5))
        .andExpect(jsonPath("$.sections[0].section").value("A"))
        .andExpect(jsonPath("$.sections[0].available").value(100))
        .andExpect(jsonPath("$.sections[0].total").value(100));

    // 1 query for existsById + 1 GROUP BY query for section counts
    assertThat(statistics.getPrepareStatementCount()).isLessThanOrEqualTo(2);
  }
}
