package com.pranta.ticketing.event.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventSeatTest {

  private static final UUID USER_ID = UUID.randomUUID();

  @Test
  void rejectsHoldWithoutUser() {
    EventSeat eventSeat = createEventSeat(new Venue("Arena", "Dhaka", null, 1));

    assertThrows(
        IllegalArgumentException.class, () -> eventSeat.hold(null, Instant.now().plusSeconds(60)));
  }

  @Test
  void rejectsHoldWithoutFutureExpiry() {
    EventSeat eventSeat = createEventSeat(new Venue("Arena", "Dhaka", null, 1));

    assertThrows(IllegalArgumentException.class, () -> eventSeat.hold(USER_ID, null));
    assertThrows(IllegalArgumentException.class, () -> eventSeat.hold(USER_ID, Instant.EPOCH));
  }

  @Test
  void rejectsSeatFromDifferentVenue() {
    Venue eventVenue = new Venue("Arena", "Dhaka", null, 1);
    Venue seatVenue = new Venue("Theatre", "Dhaka", null, 1);

    assertThrows(
        IllegalArgumentException.class,
        () -> new EventSeat(createEvent(eventVenue), new Seat(seatVenue, "A", "A", 1), 1000));
  }

  private EventSeat createEventSeat(Venue venue) {
    return new EventSeat(createEvent(venue), new Seat(venue, "A", "A", 1), 1000);
  }

  private Event createEvent(Venue venue) {
    Instant startsAt = Instant.parse("2026-12-01T10:00:00Z");
    return new Event(
        venue,
        "Test event",
        null,
        "MUSIC",
        startsAt,
        startsAt.plusSeconds(3600),
        startsAt.minusSeconds(3600));
  }
}
