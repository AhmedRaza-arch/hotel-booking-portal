-- Hotel Booking Portal - sample data (6 hotels, one room category each)
-- Images are resolved by the Angular app from /hotels/<file>.

INSERT INTO hotels (id, name, city, region, address_line, description, star_rating) VALUES (1, 'The Marine Crest', 'Mumbai', 'Maharashtra', 'Netaji Subhash Chandra Bose Road, Marine Drive, Mumbai 400020', 'A 1930s Art Deco landmark restored with a quiet modern interior, facing the Arabian Sea along the Queen''s Necklace. Rooms look out over the curve of Marine Drive, and the rooftop pool is the best place in the city to watch the sun go down. Ten minutes from Churchgate station and the business district of Nariman Point.', 5);
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (1, 0, 'Rooftop infinity pool');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (1, 1, 'Sea-view all-day dining');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (1, 2, 'Spa and wellness studio');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (1, 3, 'High-speed Wi-Fi');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (1, 4, '24-hour concierge');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (1, 5, 'Airport transfers on request');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (1, 0, 'hotels/marine-crest-1.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (1, 1, 'hotels/marine-crest-2.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (1, 2, 'hotels/marine-crest-3.svg');
INSERT INTO room_types (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES (1, 1, 'Deluxe Sea-View Room', 'King bed, floor-to-ceiling windows facing the Arabian Sea, marble bathroom with rain shower, work desk and complimentary breakfast.', 12500.00, 8, 2);

INSERT INTO hotels (id, name, city, region, address_line, description, star_rating) VALUES (2, 'Calangute Palms Resort', 'Goa', 'Goa', 'Candolim-Calangute Road, North Goa 403516', 'A low-rise resort of whitewashed Portuguese-style villas set among coconut palms, a five-minute walk from the beach. Spend mornings at the lagoon pool, afternoons at the Ayurvedic spa and evenings at the beach shack serving Goan seafood. Quiet by design, yet close to the markets and cafes of Calangute.', 4);
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (2, 0, 'Lagoon pool');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (2, 1, 'Ayurvedic spa');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (2, 2, 'Beach shack restaurant');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (2, 3, 'Sunrise yoga deck');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (2, 4, 'Complimentary breakfast');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (2, 5, 'Free parking');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (2, 0, 'hotels/calangute-palms-1.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (2, 1, 'hotels/calangute-palms-2.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (2, 2, 'hotels/calangute-palms-3.svg');
INSERT INTO room_types (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES (2, 2, 'Garden Villa Room', 'Ground-floor villa room opening to a private garden sit-out, queen bed, rain shower and a mini-bar stocked with local drinks.', 8900.00, 6, 3);

INSERT INTO hotels (id, name, city, region, address_line, description, star_rating) VALUES (3, 'Amber Court Haveli', 'Jaipur', 'Rajasthan', 'Gangapole Road, Old City, Jaipur 302002', 'A 19th-century merchant''s haveli, carefully restored around a frescoed courtyard in the Pink City. Hand-painted arches, carved jharokha windows and a candle-lit rooftop restaurant make this a stay rooted in Rajasthani craft. The City Palace and Hawa Mahal are a short walk away.', 4);
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (3, 0, 'Frescoed courtyard');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (3, 1, 'Rooftop restaurant');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (3, 2, 'Heritage walk with a local guide');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (3, 3, 'Folk music evenings');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (3, 4, 'Free Wi-Fi');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (3, 5, 'Complimentary breakfast');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (3, 0, 'hotels/amber-court-1.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (3, 1, 'hotels/amber-court-2.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (3, 2, 'hotels/amber-court-3.svg');
INSERT INTO room_types (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES (3, 3, 'Heritage Courtyard Room', 'Vaulted ceilings with hand-painted motifs, four-poster bed, courtyard-facing balcony and a marble bathroom with a deep soaking tub.', 9800.00, 5, 2);

INSERT INTO hotels (id, name, city, region, address_line, description, star_rating) VALUES (4, 'Pichola Lake Residency', 'Udaipur', 'Rajasthan', 'Lal Ghat, Near Lake Pichola, Udaipur 313001', 'Perched on the ghats of Lake Pichola, this residency looks across the water to the City Palace and the Aravalli hills. Every room has a lake view, and dinners are served on the terrace at the water''s edge. Boat rides at dusk can be arranged from the hotel''s private jetty.', 5);
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (4, 0, 'Private lake jetty');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (4, 1, 'Terrace dining on the water');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (4, 2, 'Infinity pool');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (4, 3, 'Spa');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (4, 4, 'Sunset boat rides');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (4, 5, 'Airport transfers on request');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (4, 0, 'hotels/pichola-lake-1.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (4, 1, 'hotels/pichola-lake-2.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (4, 2, 'hotels/pichola-lake-3.svg');
INSERT INTO room_types (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES (4, 4, 'Lake-View Room', 'Arched windows framing Lake Pichola, king bed, seating alcove, bathrobes and a complimentary welcome drink on arrival.', 14200.00, 4, 2);

INSERT INTO hotels (id, name, city, region, address_line, description, star_rating) VALUES (5, 'Lotus Backwater Retreat', 'Alappuzha', 'Kerala', 'Punnamada Lake Road, Alappuzha 688013', 'Eight kilometres from the town, this retreat of timber and thatch cottages sits on a quiet bend of the Vembanad backwaters. Wake to birdsong, take a canoe through the village canals and eat Kerala meals prepared from the on-site kitchen garden. The setting is deliberately unhurried.', 4);
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (5, 0, 'Backwater canoe rides');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (5, 1, 'Kitchen-garden restaurant');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (5, 2, 'Ayurvedic massage');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (5, 3, 'Fishing and village tours');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (5, 4, 'Free Wi-Fi');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (5, 5, 'Complimentary breakfast');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (5, 0, 'hotels/lotus-backwater-1.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (5, 1, 'hotels/lotus-backwater-2.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (5, 2, 'hotels/lotus-backwater-3.svg');
INSERT INTO room_types (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES (5, 5, 'Backwater Cottage', 'Stand-alone timber cottage with a private veranda over the water, king bed, outdoor shower and mosquito-net canopy.', 7600.00, 6, 3);

INSERT INTO hotels (id, name, city, region, address_line, description, star_rating) VALUES (6, 'Pine Ridge Lodge', 'Manali', 'Himachal Pradesh', 'Old Manali Road, Manali 175131', 'A small stone-and-cedar lodge among deodar pines above the Beas river, with the Pir Panjal range filling every window. A wood-burning lounge, a hearty Himachali kitchen and a guide desk for treks and the Solang valley make it a favourite with walkers. With only two rooms, it books out early.', 4);
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (6, 0, 'Wood-burning lounge');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (6, 1, 'Himachali home-style kitchen');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (6, 2, 'Trek and adventure desk');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (6, 3, 'Heated rooms');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (6, 4, 'Free Wi-Fi');
INSERT INTO hotel_amenities (hotel_id, sort_order, amenity) VALUES (6, 5, 'Free parking');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (6, 0, 'hotels/pine-ridge-1.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (6, 1, 'hotels/pine-ridge-2.svg');
INSERT INTO hotel_images (hotel_id, sort_order, image_path) VALUES (6, 2, 'hotels/pine-ridge-3.svg');
INSERT INTO room_types (id, hotel_id, name, description, price_per_night, total_rooms, max_guests) VALUES (6, 6, 'Mountain View Room', 'Cedar-panelled room with a king bed, wool blankets, room heater and a window seat facing the snow peaks.', 5400.00, 2, 2);
