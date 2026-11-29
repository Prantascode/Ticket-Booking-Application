package com.pranta.ticketing.event.infrastructure;

import com.pranta.ticketing.event.domain.Event;
import com.pranta.ticketing.event.domain.EventSeat;
import com.pranta.ticketing.event.domain.Seat;
import com.pranta.ticketing.event.domain.Venue;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

  // 5 sections x 10 rows x 10 seats = 500 seats
  private static final List<String> SECTIONS = List.of("VIP", "A", "B", "C", "D");
  private static final List<String> ROWS =
      List.of("A", "B", "C", "D", "E", "F", "G", "H", "I", "J");
  private static final int SEATS_PER_ROW = 10;

  private final VenueRepository venues;
  private final SeatRepository seats;
  private final EventRepository events;
  private final EventSeatRepository eventSeats;

  public DevDataSeeder(
      VenueRepository venues,
      SeatRepository seats,
      EventRepository events,
      EventSeatRepository eventSeats) {
    this.venues = venues;
    this.seats = seats;
    this.events = events;
    this.eventSeats = eventSeats;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (venues.count() > 0) {
      log.info("Dev seed skipped: venues already exist");
      return;
    }

    Venue venue = venues.save(new Venue("Grand Arena", "Dhaka", "Demo address", 500));
    List<Seat> venueSeats = seats.saveAll(createSeats(venue));

    Instant now = Instant.now();
    List<Event> savedEvents =
        events.saveAll(
            List.of(
                newEvent(venue, "Comedy Night", "COMEDY", now.plus(Duration.ofDays(7))),
                newEvent(venue, "Rock Live in Concert", "MUSIC", now.plus(Duration.ofDays(14))),
                newEvent(venue, "Tech Summit", "CONFERENCE", now.plus(Duration.ofDays(30)))));

    List<EventSeat> all = new ArrayList<>();
    for (Event event : savedEvents) {
      for (Seat seat : venueSeats) {
        all.add(new EventSeat(event, seat, priceCentsFor(seat.getSection())));
      }
    }
    eventSeats.saveAll(all);

    log.info(
        "Dev seed done: 1 venue, {} seats, {} events, {} event seats",
        venueSeats.size(),
        savedEvents.size(),
        all.size());
  }

  private List<Seat> createSeats(Venue venue) {
    List<Seat> result = new ArrayList<>();
    for (String section : SECTIONS) {
      for (String row : ROWS) {
        for (int number = 1; number <= SEATS_PER_ROW; number++) {
          result.add(new Seat(venue, section, row, number));
        }
      }
    }
    return result;
  }

  private Event newEvent(Venue venue, String title, String category, Instant startsAt) {
    Event event =
        new Event(
            venue,
            title,
            "Demo event for local development",
            category,
            startsAt,
            startsAt.plus(Duration.ofHours(3)),
            Instant.now().minus(Duration.ofDays(1))); // sales already open
    event.putOnSale();
    return event;
  }

  private long priceCentsFor(String section) {
    return switch (section) {
      case "VIP" -> 10_000;
      case "A" -> 7_500;
      case "B" -> 5_000;
      case "C" -> 3_500;
      default -> 2_500;
    };
  }
}
