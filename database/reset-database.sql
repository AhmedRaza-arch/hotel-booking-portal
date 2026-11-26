-- DEV ONLY: wipes ALL data and recreates an empty database. Flyway rebuilds schema + sample data on next start.
DROP DATABASE IF EXISTS hotel_booking;
CREATE DATABASE hotel_booking CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
