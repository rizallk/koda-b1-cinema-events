CREATE DATABASE kodacinema;

SELECT datname FROM pg_database;

select * from studios;
select * from users;
select * from seats;

SELECT table_name 
FROM information_schema.tables 
WHERE table_schema = 'public';

select * from bookings;
select * from booking_items;
select * from cinemas;
select * from studios;
select * from seats;
select * from showtimes;
select * from showtime_seats;


DELETE FROM bookings;
DELETE FROM booking_items;
