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

## Access and refresh token decisions

**Status:** Accepted

### Why are access tokens short-lived?

An access token is a bearer credential: anyone who obtains it can act as its subject until it expires. Keeping its lifetime short limits the time available to misuse a stolen token and avoids requiring a database lookup on every authenticated request. The API validates the signed token and its expiry on each request; clients obtain a replacement access token through the refresh endpoint. Access-token lifetime is configured separately from refresh-token lifetime.

### What is the difference between an authentication entry point and an access-denied handler?

An authentication entry point handles requests that need authentication but have no valid authenticated principal, such as a missing, invalid, or expired bearer token. Its response is normally `401 Unauthorized`. An access-denied handler handles an authenticated principal that lacks permission for the requested resource; its response is normally `403 Forbidden`.

`SecurityConfig` explicitly configures an `HttpStatusEntryPoint` that returns `401`. It does not configure a custom access-denied handler, so Spring Security's default handler applies to authorization failures.

### Why do refresh tokens exist?

If clients had to sign in again whenever a short-lived access token expired, the security benefit would come at the cost of frequent credential entry. A longer-lived refresh token lets a client obtain a fresh access token without resubmitting the user's password. Refresh tokens are sent only to the refresh and logout endpoints, not with ordinary API requests, and can be revoked server-side.

### Why store only a hash of a refresh token?

A refresh token is a bearer credential, so a plaintext database leak would expose usable tokens. The service generates a cryptographically random opaque token, returns the raw value to the client once, and stores its SHA-256 hash. On refresh or logout, it hashes the submitted value and looks up the matching record. Because these tokens contain 256 bits of random entropy, a fast one-way hash is appropriate; unlike human passwords, they are not vulnerable to practical dictionary guessing.

### What are token families?

A token family groups the refresh tokens issued along one login session. Login starts a family with a new identifier. Each replacement token keeps that family identifier, letting the server revoke the session's active refresh tokens together if the session is logged out or suspected to be compromised. Separate logins start separate families.

### Why rotate refresh tokens?

Each successful refresh issues a new refresh token and revokes the token that was presented, recording which token replaced it. A refresh token is therefore intended for one successful use. Rotation narrows the usefulness of a copied token: after the legitimate client exchanges it, that old value cannot be used for another refresh.

### How can refresh-token theft happen, and why does reuse signal compromise?

A refresh token can be stolen from a compromised client, device, or storage location, or exposed in transit if transport security is inadequate. A stolen access token is useful only until its short expiry; a stolen refresh token can keep minting new access tokens and replacements, so it presents a longer-lived risk.

After rotation, the original refresh token is revoked. If that same value is later presented again, the server knows a credential that should no longer be usable has been copied or replayed. It cannot reliably distinguish the legitimate client from the thief, so the service treats reuse as a compromise signal, attempts to revoke the token's family, and rejects the request. The user must authenticate again to establish a new session.
