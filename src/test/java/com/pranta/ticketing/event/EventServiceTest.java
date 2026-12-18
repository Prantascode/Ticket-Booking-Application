package com.pranta.ticketing.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pranta.ticketing.common.exception.exceptions.InvalidRequestException;
import com.pranta.ticketing.common.exception.exceptions.ResourceNotFoundException;
import com.pranta.ticketing.event.api.dto.CreateEventRequest;
import com.pranta.ticketing.event.api.dto.EventAvailabilityResponse;
import com.pranta.ticketing.event.api.dto.EventResponse;
import com.pranta.ticketing.event.api.dto.EventSeatsRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsResponse;
import com.pranta.ticketing.event.api.dto.UpdateEventRequest;
import com.pranta.ticketing.event.application.EventServiceImpl;
import com.pranta.ticketing.event.domain.Event;
import com.pranta.ticketing.event.domain.EventSeatStatus;
import com.pranta.ticketing.event.domain.EventStatus;
import com.pranta.ticketing.event.domain.Venue;
import com.pranta.ticketing.event.infrastructure.EventRepository;
import com.pranta.ticketing.event.infrastructure.EventSeatAvailabilityProjection;
import com.pranta.ticketing.event.infrastructure.EventSeatProjection;
import com.pranta.ticketing.event.infrastructure.EventSeatRepository;
import com.pranta.ticketing.event.infrastructure.VenueRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

  @Mock private EventRepository events;
  @Mock private EventSeatRepository eventSeats;
  @Mock private VenueRepository venues;

  @InjectMocks private EventServiceImpl eventService;

  @Test
  void getEventSeatsReturnsEmptyWhenEventNotFound() {
    UUID eventId = UUID.randomUUID();
    when(events.existsById(eventId)).thenReturn(false);

    Optional<EventSeatsResponse> result =
        eventService.getEventSeats(eventId, new EventSeatsRequest(null, null));

    assertTrue(result.isEmpty());
    verifyNoInteractions(eventSeats);
  }

  @Test
  void getEventSeatsGroupsBySectionAndRowWithPriceAndStatus() {
    UUID eventId = UUID.randomUUID();
    UUID es1 = UUID.randomUUID();
    UUID s1 = UUID.randomUUID();
    UUID es2 = UUID.randomUUID();
    UUID s2 = UUID.randomUUID();
    UUID es3 = UUID.randomUUID();
    UUID s3 = UUID.randomUUID();

    when(events.existsById(eventId)).thenReturn(true);
    when(eventSeats.findSeatsByEventId(eventId, null, null))
        .thenReturn(
            List.of(
                new EventSeatProjection(es1, s1, "A", "A", 1, 7500L, EventSeatStatus.AVAILABLE),
                new EventSeatProjection(es2, s2, "A", "B", 2, 7500L, EventSeatStatus.HELD),
                new EventSeatProjection(es3, s3, "VIP", "A", 1, 10000L, EventSeatStatus.BOOKED)));

    Optional<EventSeatsResponse> result =
        eventService.getEventSeats(eventId, new EventSeatsRequest("   ", null));

    assertTrue(result.isPresent());
    EventSeatsResponse response = result.get();
    assertEquals(eventId, response.eventId());
    assertEquals(2, response.sections().size());

    EventSeatsResponse.SectionGroup sectionA = response.sections().get(0);
    assertEquals("A", sectionA.section());
    assertEquals(2, sectionA.rows().size());
    assertEquals("A", sectionA.rows().get(0).row());
    assertEquals(1, sectionA.rows().get(0).seats().size());
    assertEquals(es1, sectionA.rows().get(0).seats().get(0).id());
    assertEquals(7500L, sectionA.rows().get(0).seats().get(0).priceCents());
    assertEquals(EventSeatStatus.AVAILABLE, sectionA.rows().get(0).seats().get(0).status());

    assertEquals("B", sectionA.rows().get(1).row());
    assertEquals(EventSeatStatus.HELD, sectionA.rows().get(1).seats().get(0).status());

    EventSeatsResponse.SectionGroup sectionVip = response.sections().get(1);
    assertEquals("VIP", sectionVip.section());
    assertEquals(10000L, sectionVip.rows().get(0).seats().get(0).priceCents());
    assertEquals(EventSeatStatus.BOOKED, sectionVip.rows().get(0).seats().get(0).status());

    verify(eventSeats).findSeatsByEventId(eventId, null, null);
  }

  @Test
  void getEventSeatsForwardsSectionAndStatusFilters() {
    UUID eventId = UUID.randomUUID();
    when(events.existsById(eventId)).thenReturn(true);
    when(eventSeats.findSeatsByEventId(eventId, "VIP", EventSeatStatus.AVAILABLE))
        .thenReturn(List.of());

    Optional<EventSeatsResponse> result =
        eventService.getEventSeats(
            eventId, new EventSeatsRequest(" VIP ", EventSeatStatus.AVAILABLE));

    assertTrue(result.isPresent());
    assertTrue(result.get().sections().isEmpty());
    verify(eventSeats).findSeatsByEventId(eventId, "VIP", EventSeatStatus.AVAILABLE);
  }

  @Test
  void getEventAvailabilityReturnsEmptyWhenEventNotFound() {
    UUID eventId = UUID.randomUUID();
    when(events.existsById(eventId)).thenReturn(false);

    Optional<EventAvailabilityResponse> result = eventService.getEventAvailability(eventId);

    assertTrue(result.isEmpty());
    verifyNoInteractions(eventSeats);
  }

  @Test
  void getEventAvailabilityReturnsCountsPerSection() {
    UUID eventId = UUID.randomUUID();
    when(events.existsById(eventId)).thenReturn(true);
    when(eventSeats.findAvailabilityByEventId(eventId))
        .thenReturn(
            List.of(
                new EventSeatAvailabilityProjection("A", 80, 10, 10, 100),
                new EventSeatAvailabilityProjection("VIP", 15, 3, 2, 20)));

    Optional<EventAvailabilityResponse> result = eventService.getEventAvailability(eventId);

    assertTrue(result.isPresent());
    EventAvailabilityResponse response = result.get();
    assertEquals(eventId, response.eventId());
    assertEquals(95, response.totalAvailable());
    assertEquals(2, response.sections().size());

    assertEquals("A", response.sections().get(0).section());
    assertEquals(80, response.sections().get(0).available());
    assertEquals(10, response.sections().get(0).held());
    assertEquals(10, response.sections().get(0).booked());
    assertEquals(100, response.sections().get(0).total());

    assertEquals("VIP", response.sections().get(1).section());
    assertEquals(15, response.sections().get(1).available());
  }

  @Test
  void createEventSavesAndReturnsResponse() {
    UUID venueId = UUID.randomUUID();
    Venue venue = new Venue("Arena", "Dhaka", "123 Street", 5000);
    Instant startsAt = Instant.now().plus(5, ChronoUnit.DAYS);
    Instant endsAt = startsAt.plus(3, ChronoUnit.HOURS);
    Instant saleStartsAt = Instant.now().plus(1, ChronoUnit.DAYS);

    CreateEventRequest request =
        new CreateEventRequest(
            venueId, " Rock Night ", "Live music", " MUSIC ", startsAt, endsAt, saleStartsAt);

    when(venues.findById(venueId)).thenReturn(Optional.of(venue));
    when(events.save(any(Event.class))).thenAnswer(invocation -> invocation.getArgument(0));

    EventResponse response = eventService.createEvent(request);

    assertEquals("Rock Night", response.title());
    assertEquals("MUSIC", response.category());
    assertEquals("Arena", response.venueName());
    assertEquals(EventStatus.DRAFT, response.status());
    verify(events).save(any(Event.class));
  }

  @Test
  void createEventThrowsWhenEndTimeBeforeStartTime() {
    Instant startsAt = Instant.now().plus(5, ChronoUnit.DAYS);
    Instant endsAt = startsAt.minus(1, ChronoUnit.HOURS);
    CreateEventRequest request =
        new CreateEventRequest(
            UUID.randomUUID(), "Title", null, "MUSIC", startsAt, endsAt, Instant.now());

    assertThrows(InvalidRequestException.class, () -> eventService.createEvent(request));
    verifyNoInteractions(venues, events);
  }

  @Test
  void updateEventUpdatesFieldsAndStatus() {
    UUID eventId = UUID.randomUUID();
    UUID venueId = UUID.randomUUID();
    Venue oldVenue = new Venue("Old Arena", "Dhaka", "1 Road", 1000);
    Venue newVenue = new Venue("New Arena", "Chittagong", "2 Road", 2000);
    Instant startsAt = Instant.now().plus(5, ChronoUnit.DAYS);
    Instant endsAt = startsAt.plus(2, ChronoUnit.HOURS);
    Instant saleStartsAt = Instant.now().plus(1, ChronoUnit.DAYS);
    Event existing = new Event(oldVenue, "Old", "Desc", "MUSIC", startsAt, endsAt, saleStartsAt);

    UpdateEventRequest request =
        new UpdateEventRequest(
            venueId,
            " Updated ",
            "New Desc",
            " CONCERT ",
            startsAt,
            endsAt,
            saleStartsAt,
            EventStatus.ON_SALE);

    when(events.findById(eventId)).thenReturn(Optional.of(existing));
    when(venues.findById(venueId)).thenReturn(Optional.of(newVenue));
    when(events.save(existing)).thenReturn(existing);

    EventResponse response = eventService.updateEvent(eventId, request);

    assertEquals("Updated", response.title());
    assertEquals("CONCERT", response.category());
    assertEquals("New Arena", response.venueName());
    assertEquals(EventStatus.ON_SALE, response.status());
    verify(events).save(existing);
  }

  @Test
  void deleteEventDeletesWhenExists() {
    UUID eventId = UUID.randomUUID();
    when(events.existsById(eventId)).thenReturn(true);

    eventService.deleteEvent(eventId);

    verify(events).deleteById(eventId);
  }

  @Test
  void deleteEventThrowsWhenMissing() {
    UUID eventId = UUID.randomUUID();
    when(events.existsById(eventId)).thenReturn(false);

    assertThrows(ResourceNotFoundException.class, () -> eventService.deleteEvent(eventId));
  }
}
