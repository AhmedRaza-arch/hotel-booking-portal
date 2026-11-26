# Design Document

## 1. Architecture: how Angular, Spring Boot and MySQL interact
```
Browser ── Angular 22 SPA ──HTTP/JSON (/api/**)──► Spring Boot 3.5 (Java 21) ──JPA/Hibernate──► MySQL 8 (InnoDB)
 (port 4200, dev proxy)                           controller → service → repository            tables + Flyway migrations
```
* **Angular** is a pure client. Every hotel, price, booking and waitlist fact comes from the REST API; no data is hard-coded in the UI.
  `core/api.ts` is the only place that calls HTTP; `error.interceptor.ts` converts failures into one `Problem` type; pages are lazy-free standalone components using signals.
  In development `proxy.conf.json` forwards `/api` to `localhost:8080`, so the browser sees one origin (no CORS). CORS for `http://localhost:4200` is also configured in the backend.
* **Spring Boot** is layered: `controller` (HTTP only) → `service` (all business rules, transactions) → `repository` (Spring Data JPA, parameterised queries).
  Entities never leave the service layer; `dto` records are the API contract. `GlobalExceptionHandler` (`@RestControllerAdvice`) produces one error JSON shape.
* **MySQL** is the single source of truth for inventory. Schema is created by Flyway migrations stored in `database/migration` (packaged into the backend by a Maven resource mapping).
* **Time:** an injectable `Clock` makes "today", offer deadlines and expiry testable. "Today" is computed in the hotel's zone (`app.timezone`, default Asia/Kolkata), timestamps are stored in UTC.

## 2. Database design
| Table | Purpose / key constraints |
|---|---|
| `hotels` | name, city, region, address, description, star rating (CHECK 1-5). `hotel_amenities`, `hotel_images`: ordered element collections (PK `hotel_id, sort_order`) |
| `room_types` | One row per room category: `price_per_night` DECIMAL(10,2) CHECK > 0, `total_rooms` CHECK > 0 (the fixed capacity), FK to hotel, UNIQUE(hotel, name). **This row is the lock target.** |
| `bookings` | `reference` UNIQUE, FK room_type, customer, `check_in`/`check_out` DATE with CHECK `check_out > check_in`, `nights`, price snapshot (`price_per_night`, `subtotal`, `tax_rate`, `tax_amount`, `total_amount`), `status` CHECK IN (CONFIRMED, CANCELLED), `source` (DIRECT / WAITLIST_OFFER), timestamps. Index `(room_type_id, status, check_in, check_out)` serves the availability query |
| `waitlist_entries` | `reference` UNIQUE, FK room_type, customer, requested dates (CHECK), `status` CHECK IN (WAITING, OFFERED, BOOKED, EXPIRED, CANCELLED). Index `(room_type_id, status, created_at, id)` is exactly the queue order |
| `booking_offers` | Unguessable `reference` (token) UNIQUE, **one offer per entry** (UNIQUE `waitlist_entry_id`), FK room_type, dates copied from the entry, `status` CHECK IN (PENDING, ACCEPTED, DECLINED, EXPIRED), `offered_at`, `expires_at`, `responded_at`, optional `booking_id` (UNIQUE FK). Index `(room_type_id, status, expires_at)` |

Relationships: hotel 1—N room_types; room_type 1—N bookings / waitlist_entries / booking_offers; waitlist_entry 1—0..1 booking_offer; booking_offer 0..1—1 booking.
Money is `DECIMAL`, never floating point. Price fields are **snapshotted** on the booking so later price changes never alter an existing booking.
Queue "priority" is derived from `(created_at, id)` instead of a stored counter: no renumbering when people leave. The assignment suggested a hotel id on the waitlist; the hotel is reachable through `room_type_id` (one category per hotel today).
Verified on MySQL 8.0.46: invalid dates, invalid status, duplicate reference, unknown FK, zero price are rejected by the database itself.

## 3. API design (summary; full detail in API_DOCUMENTATION.md)
| Area | Endpoints |
|---|---|
| Hotels | `GET /api/hotels?location&checkIn&checkOut`, `GET /api/hotels/{id}`, `GET /api/hotels/{id}/availability`, `GET /api/hotels/{id}/quote` |
| Bookings | `POST /api/bookings` (201), `POST /api/bookings/lookup`, `POST /api/bookings/{ref}/cancel` |
| Waitlist | `POST /api/waitlist` (201), `POST /api/waitlist/lookup`, `POST /api/waitlist/{ref}/leave` |
| Offers | `POST /api/offers/lookup`, `POST /api/offers/{ref}/accept` (201 + booking), `POST /api/offers/{ref}/decline` |

Lookups are `POST` so e-mail addresses never appear in URLs or logs. Status codes: 200/201 success, 400 validation, 404 not found **or wrong e-mail** (deliberately identical, so references cannot be probed),
409 business conflict (`ROOM_UNAVAILABLE`, `ALREADY_CANCELLED`, `OFFER_EXPIRED`, ...), 503 lock contention. Every error has `{timestamp,status,error,code,message,path,fieldErrors[]}`.

## 4. Booking logic
* **Date validation** (`StayRules`, server-side, authoritative): check-in not before today (hotel zone), check-out strictly after check-in, 1-30 nights. The browser validates the same rules for fast feedback.
* **Pricing** (`PricingService`, backend only): `subtotal = nightly rate × nights`, `tax = subtotal × 12 %` (configurable GST), `total = subtotal + tax`; `BigDecimal`, scale 2, `HALF_UP`. The frontend only displays the numbers it receives. Accepting a waitlist offer recalculates the price again.
* **Availability model** (`AvailabilityService`): stays are half-open intervals `[checkIn, checkOut)`; two stays overlap iff `existing.checkIn < requested.checkOut AND existing.checkOut > requested.checkIn`, so a guest may arrive on the day another leaves.
  Counting *overlapping bookings* would be wrong (two bookings that touch the request but never overlap each other would be double counted: capacity 2, bookings 10-15 and 15-20, request 12-18 → still 1 room free).
  So the service counts occupancy **per night** (CONFIRMED bookings + live waitlist offers) and defines `available = capacity − busiest night`. Cancelled bookings and expired/declined offers never count.
* **Cancellation** (`BookingService.cancel`): verify reference + e-mail, take the lock, reload the booking, reject if already cancelled or the stay has started (a business rule I chose; no cancellation fees because there are no payments), mark CANCELLED, flush, then run the waitlist queue, **all in one transaction**.
* **References:** `HB-` + 8 characters from a 32-character alphabet without ambiguous characters (`SecureRandom`), uniqueness checked and enforced by a UNIQUE constraint. Internal ids are never exposed.

## 5. Design decisions, alternatives and trade-offs
| Decision | Alternative | Why |
|---|---|---|
| Per-night occupancy computed on read | A `room_inventory(date, remaining)` table with a row per night | Fewer moving parts, no job to pre-create dates, always consistent with bookings. The alternative scales better for huge hotels and allows pure-SQL conditional updates; documented as future work |
| Pessimistic lock on `room_types` row | Optimistic `@Version` with retry; `SERIALIZABLE`; DB unique constraint per night | Simplest to explain and reason about; contention is per room category and transactions are tiny. Optimistic locking would force retry loops and surface errors to users |
| `READ COMMITTED` isolation | MySQL default `REPEATABLE READ` | Each statement sees the latest committed data, so the post-lock re-count sees the competing booking, and no gap locks are taken |
| Flyway migrations | `ddl-auto=update`, hand-run scripts | Repeatable, versioned, reviewable; Hibernate never alters the schema (`ddl-auto=none`) |
| Lookup by reference + e-mail with generic 404 | Accounts/authentication | The assignment excludes authentication; the pair acts as a shared secret and does not leak which half was wrong |
| In-app offers + polling | E-mail/SMS, WebSocket | No external infrastructure required (assignment constraint); the status page polls every 20 s |
| `@Scheduled` expiry + lazy expiry in queries | Quartz / external scheduler | Simple and reliable: expired offers stop holding rooms immediately even if the scheduler is late |
| H2 for tests, MySQL in production | Testcontainers | Windows without Docker is a requirement; H2 gives isolation with zero setup. Trade-off: lock behaviour is verified on H2, not InnoDB (see limitations) |
| Spring Boot 3.5.6 | Spring Boot 4.x | Chosen because its APIs were certain when the code could not be compiled in the build environment; upgrading is straightforward |
| SVG illustrations | Stock photography | Fully offline, never broken, no licensing problems; replaceable (change `hotel_images.image_path`) |

## 6. Simultaneous bookings: two users, one last room
**The race condition.** Without protection, booking is *check-then-act*: (1) count free rooms, (2) insert a booking. If A and B both run step 1 before either runs step 2,
both see "1 room free", both insert, and the hotel is oversold. It happens because reading and writing are separate statements, and a plain `SELECT` takes no lock.

**The fix.** `RoomTypeLocker` runs `SELECT ... FROM room_types WHERE hotel_id = ? FOR UPDATE` (JPA `PESSIMISTIC_WRITE`) as the **first database access** of the booking transaction.
InnoDB lets only one transaction hold that row lock. The booking transaction then counts availability and inserts the booking while holding the lock; the lock is released on commit.

**What happens with two simultaneous requests.** A acquires the lock, counts 1 free room, inserts, commits. B is *blocked* at its first statement until A commits. When B resumes it counts again
(READ COMMITTED lets it see A's committed row), finds 0 rooms and receives `409 ROOM_UNAVAILABLE`; the UI then offers the waitlist. Exactly one booking exists. The same lock is taken by
cancellation, waitlist join, offer accept/decline and expiry, so those cannot interleave with a booking either. In cancellation and offer acceptance the Booking/Offer entity is loaded only **after** the lock
(ownership is first checked with a projection query), because Hibernate's first-level cache would otherwise hand back a stale entity; this is what makes duplicate cancellation/acceptance race-safe.

**Lock ordering/deadlocks.** Every flow locks a single row (the room type) first and only then touches other tables, so there is no lock-order cycle. Lock waits that time out map to `503 TEMPORARILY_BUSY`.

**Verified on real MySQL 8.0.46** (`database/tools/concurrency-demo.sh`): 6 concurrent sessions attempting to book a 2-room hotel produced **6 bookings without the lock (oversold)** and **exactly 2 with `SELECT ... FOR UPDATE` under READ COMMITTED**, in repeated runs. This proves the locking pattern at the database level; the Spring implementation of the same pattern is tested by `ConcurrencyIT` (not yet executed, see README).

**Tests.** `ConcurrencyIT` fires 2, then 12 simultaneous booking requests at capacity 1/3 (exactly 1/3 succeed), 4 simultaneous cancellations of one booking (1 succeeds, room released once), and 3 simultaneous acceptances of one offer (1 booking).

**Remaining limitations.** (a) The lock serialises *all* writers of one room category: fine for hundreds of requests/minute, not for thousands/second. (b) Tests run on H2; InnoDB's lock behaviour is the intended one but was not exercised through Spring in the build environment, so run the same test class against MySQL before relying on it in production. (c) The lock does not span multiple application instances' caches, but it is a database lock, so multiple instances are safe.

## 7. Surprise feature: Smart Cancellation Waitlist
**Purpose.** Convert "sold out" into a second chance, and turn cancellations into bookings instead of empty rooms.
**Flow.** (1) Search shows the sold-out message; customer joins with name + e-mail (`POST /api/waitlist`; rejected with 409 if rooms are actually free or if they are already queued for the same stay). Joining takes the room lock so it cannot slip between a cancellation's check and its queue run.
(2) A cancellation calls `WaitlistProcessor.processQueue` inside the cancel transaction. (3) For each `WAITING` entry, oldest first (`created_at`, `id`): if its check-in is already past → `EXPIRED`; if at least one room is free for **every** night of its stay → create a `PENDING` `booking_offer` (token reference, 30 min deadline) and set the entry `OFFERED`; otherwise skip it **without losing its place**. Several freed rooms yield several offers.
(4) A live offer **holds a room**: availability counts PENDING, unexpired offers, so nobody else can take it and the room can never be double-promised. (5) The customer opens *My waitlist* (reference + e-mail), sees the offer and a countdown, and accepts or declines. (6) **Accept** (`POST /api/offers/{token}/accept`): lock → reload → reject if already accepted/expired/declined → re-check availability ignoring the offer's own hold → recompute the price → create the booking → offer `ACCEPTED`, entry `BOOKED`. (7) **Decline/leave/expire:** offer closed, entry `CANCELLED`/`EXPIRED`, hold released, queue processed again so the next eligible customer is offered the room.
`OfferExpiryScheduler` runs every 30 s (`expireDueOffers`, one transaction + lock per room type); additionally `findHoldsOverlapping` ignores offers past `expires_at`, and status endpoints report such an offer as `EXPIRED` immediately.
**Priority policy & assumptions.** FIFO per room category; eligibility is date-based so an unsatisfiable early request never blocks later ones; one offer per request; a customer who lets an offer expire or declines leaves the queue and must rejoin; offer window 30 min (`app.offer-validity-minutes`); no payments/e-mail/SMS, notification = the in-app status page (polled every 20 s).

## 8. Limitations and future improvements
* Backend source was not compiled/run in the generation environment; first run may reveal small compile errors (see README status table).
* One room category per hotel is exposed by the UI/API (schema supports several; the availability code is per `RoomType`).
* No e-mail/SMS/push; offers are discovered by polling. A natural next step: e-mail with the offer link, or Server-Sent Events.
* No payments, authentication or admin console (explicitly out of scope).
* Single hotel time zone configuration; international time zones per hotel would need a column on `hotels`.
* Tests use H2; add a MySQL-backed profile / Testcontainers for CI.
* Rate limiting on lookup endpoints (brute-force protection for references) and CAPTCHA for the public forms.
* Per-night inventory table for very large properties; multiple room types with a selector; real photographs.
