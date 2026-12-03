# Design Decisions

## Use DTO projections instead of entities on read paths

**Status:** Accepted

### Context

Read endpoints in the ticketing application (such as event search, event lookup, seat listing, and section availability) are high-frequency, read-only operations (`@Transactional(readOnly = true)`). They frequently combine fields from multiple tables (`Event` + `Venue`, `EventSeat` + `Seat`) or compute aggregated counts per section.

Domain entities such as `Event` and `EventSeat` model write-side invariants and state transitions (for example `Event.putOnSale()` and `Event.cancel()`) and use `FetchType.LAZY` associations (`Event.venue`, `EventSeat.seat`).

### Decision

On read paths, repositories query directly into immutable Java `record` projections using JPQL constructor expressions (`select new ...`) rather than returning managed JPA entities.

Examples in the codebase:
- `EventRepository`: `search(...)` and `findProjectionById(...)` return `EventWithVenueProjection` instead of `Event`.
- `EventSeatRepository`: `findSeatsByEventId(...)` returns `EventSeatProjection` and `findAvailabilityByEventId(...)` returns `EventSeatAvailabilityProjection` instead of `EventSeat`.
- `EventService`: maps those projections directly to API response DTOs (`EventSummaryResponse`, `EventSeatsResponse`, `EventAvailabilityResponse`).

### Why

- **Prevents N+1 queries and `LazyInitializationException`:** Fetching `Event` or `EventSeat` entities and reading lazy associations (`venue`, `seat`) in a mapper triggers extra queries per row or fails if accessed outside the transaction. A single `JOIN` in the projection query loads everything in one round trip.
- **Avoids persistence-context and dirty-checking overhead:** Returning entities causes Hibernate to track them in the persistence context and maintain snapshots for dirty checking. Read-only projections skip entity hydration, proxies, and snapshot memory.
- **Smaller SQL and network payloads:** Projections select only the columns needed for the response (for example, `EventWithVenueProjection` omits `Event.description` and `Event.createdAt`).
- **Pushes aggregation to PostgreSQL:** `EventSeatRepository.findAvailabilityByEventId` computes `AVAILABLE`, `HELD`, `BOOKED`, and total counts using `GROUP BY s.section` in SQL rather than loading all `EventSeat` rows into JVM memory.
- **Preserves clean write/read separation:** Entities remain focused on domain behavior and consistency on write paths, while read paths stay decoupled from entity lifecycle and schema details.

### Trade-offs

- **String-coupled constructor signatures:** JPQL `select new ...` references the projection's fully qualified name and positional constructor parameters. Renaming a projection or reordering its fields requires updating the `@Query` string (verified by repository/integration tests).
- **Not suitable for mutations:** Projections are read-only snapshots and cannot be modified and flushed back to the database. Write operations must still load managed entities.
- **Extra record types:** Read shapes require small projection `record`s in `infrastructure` in addition to API DTOs in `api.dto`.
