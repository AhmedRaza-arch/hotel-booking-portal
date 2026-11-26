# Heritage Stays: Hotel Booking Portal

A full-stack hotel booking portal built for the *Interview Assignment: Hotel Booking Portal*. Customers browse hotels,
search by destination and dates, book a room, retrieve and cancel bookings with a reference + email (no accounts),
and, as the signature feature, join a **Smart Cancellation Waitlist** when a hotel is fully booked.

> **Honest status of this build (please read)**
> | Part | Status |
> |---|---|
> | Database (MySQL 8) | Schema + seed data **executed and verified** on MySQL 8.0.46 (constraints tested). The locking pattern was **proven on real InnoDB**: 6 concurrent sessions oversold a 2-room hotel (6 bookings) without the lock and produced exactly 2 with it (`database/tools/concurrency-demo.sh`). |
> | Frontend (Angular 22) | Production build **passes**; 23 unit tests **pass**; the full user journey was **driven in a real headless Chromium** (30/30 checks) against a throw-away stub of the REST contract. |
> | Backend (Spring Boot) | Fully written, but **could not be compiled or run** where it was generated (Maven Central was unreachable). It was syntax-parsed (0 errors) and cross-checked, **not compiled**. The 60+ backend tests have **not been executed**. |
>
> **Your first action:** run `.\mvnw.cmd test` in `backend` (see `docs/WINDOWS_SETUP_GUIDE.md`, step 9). If anything fails to compile, the
> error messages are short and local, and `docs/TESTING.md` lists the most likely trouble spots.
> Screenshots are **not** included because the app could not be run end-to-end here; `docs/screenshots/README.md` explains how to capture real ones.

## Technology stack
| Layer | Technology |
|---|---|
| Frontend | Angular 22 (standalone components, signals, zoneless), TypeScript, Angular Router, Reactive Forms, HttpClient |
| Backend | Java 21, Spring Boot 3.5.6, Spring Web, Spring Data JPA (Hibernate), Bean Validation, Flyway, springdoc OpenAPI, Maven (wrapper) |
| Database | MySQL 8 (InnoDB) |
| Tests | JUnit 5, Mockito, Spring Boot Test + MockMvc (H2 in-memory for isolation); Vitest + Angular TestBed |

## Features
* Browse 6 sample hotels (Mumbai, Goa, Jaipur, Udaipur, Alappuzha, Manali) with amenities, room category, nightly price, capacity and images.
* Search by destination + check-in/check-out; hotels show live availability and a backend-calculated total for the stay.
* Hotel detail page, booking form with a review step and full price breakdown, unique customer-facing booking reference (`HB-XXXXXXXX`).
* Booking retrieval and cancellation by **reference + email**, verified on the backend; duplicate cancellation is rejected.
* Availability that respects overlapping stays using half-open intervals, counted per night.
* Concurrency-safe booking: pessimistic row lock on the room category (`SELECT ... FOR UPDATE`).
* Pricing exclusively on the backend, `BigDecimal`, GST configurable (default 12%).
* **Smart Cancellation Waitlist** (below).

## The surprise feature: Smart Cancellation Waitlist
When a requested stay is fully booked, the customer sees the message "Unfortunately, no rooms are currently available..." and can join a waitlist
with name + email (no account). When anyone cancels, the **backend, in the same database transaction**, releases the room and walks the queue
(first come, first served): the first waiting request whose *every* night fits gets a **30-minute offer** that temporarily **holds a room**.
The customer sees the offer (with a live countdown) on the *My waitlist* page, and accepts or declines. Unaccepted offers expire automatically
(scheduler, every 30 s, and instantly ignored by availability once past deadline), and the room moves on to the next customer. Acceptance
re-validates the offer, re-checks availability under the lock, recalculates the price and creates the booking, exactly once.
Full details: `docs/DESIGN.md` section 7.

## Project structure
```
hotel-booking-portal/
├── backend/            Spring Boot app (mvnw.cmd, pom.xml, src/main, src/test, .env.example)
├── frontend/           Angular app (src/app/{core,shared,pages}, public/hotels = local images)
├── database/           migration/V1__create_schema.sql, V2__sample_data.sql, create/reset scripts, README
├── docs/               DESIGN, API_DOCUMENTATION, WINDOWS_SETUP_GUIDE, TESTING, INTERVIEW_PREPARATION, screenshots/
├── .gitignore  LICENSE  README.md
```
The backend packages the SQL in `database/migration` as Flyway migrations (`pom.xml` resource mapping), so there is one source of truth.

## Quick start (Windows PowerShell)
Prerequisites: JDK 21, Node.js (22.22.3+, 24.15+ or 26+), MySQL 8, internet access for the first build. Detailed, beginner-friendly steps: **`docs/WINDOWS_SETUP_GUIDE.md`**.
```powershell
# 1. Backend (terminal 1)
cd hotel-booking-portal\backend
Copy-Item .env.example .env        # then edit .env: set DB_PASSWORD
.\mvnw.cmd spring-boot:run         # http://localhost:8080  (Swagger UI: /swagger-ui.html)

# 2. Frontend (terminal 2)
cd hotel-booking-portal\frontend
npm install
npm start                          # http://localhost:4200
```
Tests: `cd backend; .\mvnw.cmd test` and `cd frontend; npm test -- --watch=false`.

## Configuration
Never commit secrets. Database settings come from environment variables or `backend/.env` (git-ignored): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
Business settings live in `backend/src/main/resources/application.properties` (`app.*`): time zone, currency, tax rate, max stay, offer validity, CORS origins.

## Sample data
Six fictional hotels with one room category each. **Pine Ridge Lodge (Manali) has only 2 rooms**, ideal for demonstrating a sold-out stay and the waitlist.

## Known limitations
See `docs/DESIGN.md` section 8. Highlights: no real payments/e-mail/SMS (in-app offers only, by design); one room category per hotel in the UI
(the schema supports more); illustrations instead of photographs; backend not compiled in the build environment (see status above).

## Approximate development effort
Roughly 2 working days for a developer new to the stack (design 0.5 d, backend 1 d, frontend 1 d, tests/docs 0.5 d). This build was produced in a single AI-assisted session.

## AI assistance disclosure
This project was designed and implemented with AI assistance (Claude). The candidate submitting it must be able to explain every part;
`docs/INTERVIEW_PREPARATION.md` is written for that purpose. All limitations above are stated deliberately, so nothing is over-claimed.
