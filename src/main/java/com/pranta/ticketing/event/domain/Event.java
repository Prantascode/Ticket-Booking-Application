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
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "events")
public class Event extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id", nullable = false)
  private Venue venue;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(columnDefinition = "text")
  private String description;

  @Column(nullable = false, length = 50)
  private String category;

  @Column(name = "starts_at", nullable = false)
  private Instant startsAt;

  @Column(name = "ends_at")
  private Instant endsAt;

  @Column(name = "sale_starts_at", nullable = false)
  private Instant saleStartsAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private EventStatus status = EventStatus.DRAFT;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Event() {
    // required by JPA
  }

  public Event(
      Venue venue,
      String title,
      String description,
      String category,
      Instant startsAt,
      Instant endsAt,
      Instant saleStartsAt) {
    this.venue = venue;
    this.title = title;
    this.description = description;
    this.category = category;
    this.startsAt = startsAt;
    this.endsAt = endsAt;
    this.saleStartsAt = saleStartsAt;
  }

  public void putOnSale() {
    if (status != EventStatus.DRAFT) {
      throw new IllegalStateException(
          "Only a draft event can be put on sale, but status is " + status);
    }
    status = EventStatus.ON_SALE;
  }

  public void cancel() {
    if (status == EventStatus.CANCELLED || status == EventStatus.COMPLETED) {
      throw new IllegalStateException("Cannot cancel an event that is " + status);
    }
    status = EventStatus.CANCELLED;
  }

  public void update(
      Venue venue,
      String title,
      String description,
      String category,
      Instant startsAt,
      Instant endsAt,
      Instant saleStartsAt,
      EventStatus status) {
    this.venue = venue;
    this.title = title;
    this.description = description;
    this.category = category;
    this.startsAt = startsAt;
    this.endsAt = endsAt;
    this.saleStartsAt = saleStartsAt;
    if (status != null) {
      this.status = status;
    }
  }

  public Venue getVenue() {
    return venue;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public String getCategory() {
    return category;
  }

  public Instant getStartsAt() {
    return startsAt;
  }

  public Instant getEndsAt() {
    return endsAt;
  }

  public Instant getSaleStartsAt() {
    return saleStartsAt;
  }

  public EventStatus getStatus() {
    return status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
