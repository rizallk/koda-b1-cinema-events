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

DELETE FROM bookings;
DELETE FROM booking_items;
