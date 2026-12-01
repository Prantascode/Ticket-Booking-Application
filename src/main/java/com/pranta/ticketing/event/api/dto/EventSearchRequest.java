package com.pranta.ticketing.event.api.dto;

import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;

public record EventSearchRequest(
    String category,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {}
