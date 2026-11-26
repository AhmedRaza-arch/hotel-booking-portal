#!/bin/bash
# Demo: run on Git Bash/WSL/Linux with the mysql client on PATH. 6 concurrent sessions try to book a 2-room hotel.
# "nolock" oversells (6 rows); "lock" (SELECT ... FOR UPDATE under READ COMMITTED, as the backend does) yields exactly 2.
# usage: race.sh lock|nolock  -> 6 concurrent "book the last rooms" transactions against room_type 6 (capacity 2)
MODE=$1
mysql hotel_booking -e "DELETE FROM bookings WHERE reference LIKE 'RACE-%'"
for i in 1 2 3 4 5 6; do
 LOCK=""; [ "$MODE" = "lock" ] && LOCK="SELECT id FROM room_types WHERE id=6 FOR UPDATE;"
 mysql hotel_booking -e "
 SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;
 START TRANSACTION;
 $LOCK
 SELECT (SELECT total_rooms FROM room_types WHERE id=6) - (SELECT COUNT(*) FROM bookings WHERE room_type_id=6 AND status='CONFIRMED' AND check_in<'2026-12-13' AND check_out>'2026-12-10') INTO @free;
 DO SLEEP(0.4);
 INSERT INTO bookings (reference,room_type_id,customer_name,customer_email,check_in,check_out,nights,price_per_night,subtotal,tax_rate,tax_amount,total_amount,status,source,created_at,updated_at)
   SELECT 'RACE-$i',6,'Racer $i','r$i@example.com','2026-12-10','2026-12-13',3,5400,16200,0.12,1944,18144,'CONFIRMED','DIRECT',NOW(6),NOW(6) FROM DUAL WHERE @free > 0;
 COMMIT;" &
done
wait
echo "$MODE: confirmed bookings for a 2-room hotel = $(mysql hotel_booking -N -e "SELECT COUNT(*) FROM bookings WHERE reference LIKE 'RACE-%'")"
mysql hotel_booking -e "DELETE FROM bookings WHERE reference LIKE 'RACE-%'"
