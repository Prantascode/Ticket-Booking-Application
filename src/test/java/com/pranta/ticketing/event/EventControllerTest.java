package com.pranta.ticketing.event;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pranta.ticketing.event.api.EventController;
import com.pranta.ticketing.event.api.dto.EventAvailabilityResponse;
import com.pranta.ticketing.event.api.dto.EventSeatsRequest;
import com.pranta.ticketing.event.api.dto.EventSeatsResponse;
import com.pranta.ticketing.event.application.EventService;
import com.pranta.ticketing.event.domain.EventSeatStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EventController.class)
class EventControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private EventService eventService;

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void getEventSeatsReturnsGroupedSeats() throws Exception {
    UUID eventId = UUID.randomUUID();
    UUID eventSeatId = UUID.randomUUID();
    UUID seatId = UUID.randomUUID();

    EventSeatsResponse response =
        new EventSeatsResponse(
            eventId,
            List.of(
                new EventSeatsResponse.SectionGroup(
                    "VIP",
                    List.of(
                        new EventSeatsResponse.RowGroup(
                            "A",
                            List.of(
                                new EventSeatsResponse.SeatInfo(
                                    eventSeatId,
                                    seatId,
                                    1,
                                    10000L,
                                    EventSeatStatus.AVAILABLE)))))));

    EventSeatsRequest expectedRequest = new EventSeatsRequest(null, null);
    when(eventService.getEventSeats(eventId, expectedRequest)).thenReturn(Optional.of(response));

    mockMvc
        .perform(get("/api/events/{id}/seats", eventId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(eventId.toString()))
        .andExpect(jsonPath("$.sections[0].section").value("VIP"))
        .andExpect(jsonPath("$.sections[0].rows[0].row").value("A"))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].id").value(eventSeatId.toString()))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].seatId").value(seatId.toString()))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].seatNumber").value(1))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].priceCents").value(10000))
        .andExpect(jsonPath("$.sections[0].rows[0].seats[0].status").value("AVAILABLE"));

    verify(eventService).getEventSeats(eventId, expectedRequest);
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void getEventSeatsBindsFilterParameters() throws Exception {
    UUID eventId = UUID.randomUUID();
    EventSeatsRequest expectedRequest = new EventSeatsRequest("VIP", EventSeatStatus.AVAILABLE);
    when(eventService.getEventSeats(eventId, expectedRequest))
        .thenReturn(Optional.of(new EventSeatsResponse(eventId, List.of())));

    mockMvc
        .perform(
            get("/api/events/{id}/seats", eventId)
                .param("section", "VIP")
                .param("status", "AVAILABLE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(eventId.toString()))
        .andExpect(jsonPath("$.sections").isEmpty());

    verify(eventService).getEventSeats(eventId, expectedRequest);
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void getEventSeatsReturnsNotFoundWhenEventMissing() throws Exception {
    UUID eventId = UUID.randomUUID();
    EventSeatsRequest expectedRequest = new EventSeatsRequest(null, null);
    when(eventService.getEventSeats(eventId, expectedRequest)).thenReturn(Optional.empty());

    mockMvc.perform(get("/api/events/{id}/seats", eventId)).andExpect(status().isNotFound());
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void getEventAvailabilityReturnsSectionCounts() throws Exception {
    UUID eventId = UUID.randomUUID();
    EventAvailabilityResponse response =
        new EventAvailabilityResponse(
            eventId,
            95L,
            List.of(
                new EventAvailabilityResponse.SectionAvailability("A", 80L, 10L, 10L, 100L),
                new EventAvailabilityResponse.SectionAvailability("VIP", 15L, 3L, 2L, 20L)));

    when(eventService.getEventAvailability(eventId)).thenReturn(Optional.of(response));

    mockMvc
        .perform(get("/api/events/{id}/availability", eventId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(eventId.toString()))
        .andExpect(jsonPath("$.totalAvailable").value(95))
        .andExpect(jsonPath("$.sections[0].section").value("A"))
        .andExpect(jsonPath("$.sections[0].available").value(80))
        .andExpect(jsonPath("$.sections[0].held").value(10))
        .andExpect(jsonPath("$.sections[0].booked").value(10))
        .andExpect(jsonPath("$.sections[0].total").value(100))
        .andExpect(jsonPath("$.sections[1].section").value("VIP"))
        .andExpect(jsonPath("$.sections[1].available").value(15));

    verify(eventService).getEventAvailability(eventId);
  }

  @Test
  @WithMockUser(username = "admin", roles = "ADMIN")
  void getEventAvailabilityReturnsNotFoundWhenEventMissing() throws Exception {
    UUID eventId = UUID.randomUUID();
    when(eventService.getEventAvailability(eventId)).thenReturn(Optional.empty());

    mockMvc.perform(get("/api/events/{id}/availability", eventId)).andExpect(status().isNotFound());
  }
}
