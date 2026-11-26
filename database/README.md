# Database

MySQL 8.0+ (InnoDB, utf8mb4). Schema and seed data are Flyway migrations, executed automatically when the backend starts:

| File | Purpose |
|---|---|
| `migration/V1__create_schema.sql` | Tables, keys, CHECK constraints, indexes |
| `migration/V2__sample_data.sql` | 6 hotels (amenities, images, one room category each) |
| `create-database.sql` | Optional: create the empty `hotel_booking` database from MySQL Workbench |
| `reset-database.sql` | **Dev only**: drop and recreate the database (all data lost) |

Tables: `hotels`, `hotel_amenities`, `hotel_images`, `room_types`, `bookings`, `waitlist_entries`, `booking_offers` (+ Flyway's `flyway_schema_history`).
Rationale and relationships: `docs/DESIGN.md` section 2.

**Verified:** both migrations were applied to MySQL 8.0.46 and constraints were exercised (zero-night stay, invalid status, duplicate reference,
unknown foreign key and zero price were all rejected).

Do not run V1/V2 manually *and* start the backend against the same database: Flyway would try to apply them again. Either let Flyway do it
(recommended), or run `reset-database.sql` first.

`tools/concurrency-demo.sh` demonstrates the overselling race and the `SELECT ... FOR UPDATE` fix on a real MySQL server (needs the `mysql` client; run from Git Bash/WSL/Linux).
