package com.pranta.ticketing.event.domain;

import com.pranta.ticketing.common.util.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(
    name = "event_seats",
    uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "seat_id"}))
public class EventSeat extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "event_id", nullable = false)
  private Event event;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "seat_id", nullable = false)
  private Seat seat;

  @Column(name = "price_cents", nullable = false)
  private long priceCents;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 15)
  private EventSeatStatus status = EventSeatStatus.AVAILABLE;

  @Column(name = "held_by")
  private UUID heldBy;

  @Column(name = "held_until")
  private Instant heldUntil;

  @Version
  @Column(nullable = false)
  private long version;

  protected EventSeat() {
    // required by JPA
  }

  public EventSeat(Event event, Seat seat, long priceCents) {
    this.event = Objects.requireNonNull(event, "event must not be null");
    this.seat = Objects.requireNonNull(seat, "seat must not be null");
    if (!Objects.requireNonNull(event.getVenue(), "event venue must not be null")
        .equals(Objects.requireNonNull(seat.getVenue(), "seat venue must not be null"))) {
      throw new IllegalArgumentException("Event and seat must belong to the same venue");
    }
    this.priceCents = priceCents;
  }

  public void hold(UUID userId, Instant until) {
    requireStatus(EventSeatStatus.AVAILABLE, "hold");
    if (userId == null) {
      throw new IllegalArgumentException("A seat hold requires a user");
    }
    if (until == null || !until.isAfter(Instant.now())) {
      throw new IllegalArgumentException("A seat hold expiry must be in the future");
    }
    status = EventSeatStatus.HELD;
    heldBy = userId;
    heldUntil = until;
  }

  public void release() {
    requireStatus(EventSeatStatus.HELD, "release");
    status = EventSeatStatus.AVAILABLE;
    heldBy = null;
    heldUntil = null;
  }

  public void book() {
    requireStatus(EventSeatStatus.HELD, "book");
    status = EventSeatStatus.BOOKED;
    heldBy = null;
    heldUntil = null;
  }

  public boolean isHoldExpired(Instant now) {
    return status == EventSeatStatus.HELD && heldUntil != null && !heldUntil.isAfter(now);
  }

  private void requireStatus(EventSeatStatus expected, String action) {
    if (status != expected) {
      throw new IllegalStateException(
          "Cannot " + action + " a seat that is " + status + " (expected " + expected + ")");
    }
  }

  public Event getEvent() {
    return event;
  }

  public Seat getSeat() {
    return seat;
  }

  public long getPriceCents() {
    return priceCents;
  }

  public EventSeatStatus getStatus() {
    return status;
  }

  public UUID getHeldBy() {
    return heldBy;
  }

  public Instant getHeldUntil() {
    return heldUntil;
  }

  public long getVersion() {
    return version;
  }
}
