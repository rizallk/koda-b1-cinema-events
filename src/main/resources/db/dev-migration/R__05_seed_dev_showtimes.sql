INSERT INTO showtimes (movie_id, studio_id, start_time, end_time, base_price, status)
SELECT m.id, st.id,
       TIMESTAMPTZ '2026-12-20 14:00:00+07',
       TIMESTAMPTZ '2026-12-20 17:05:00+07',
       55000.00,
       'SCHEDULED'
FROM movies m
JOIN cinemas c ON c.code = 'CGV-GI'
JOIN studios st ON st.cinema_id = c.id AND st.code = 'STD-01'
WHERE m.code = 'MOV-001'
  AND NOT EXISTS (
      SELECT 1 FROM showtimes s
      WHERE s.studio_id = st.id
        AND s.start_time = TIMESTAMPTZ '2026-12-20 14:00:00+07'
  );

INSERT INTO showtime_seats (showtime_id, seat_id, price, status, version)
SELECT s.id,
       seat.id,
       CASE seat.seat_type
           WHEN 'VIP' THEN s.base_price + 25000.00
           WHEN 'SWEETBOX' THEN s.base_price * 2
           ELSE s.base_price
       END,
       'AVAILABLE',
       0
FROM showtimes s
JOIN seats seat ON seat.studio_id = s.studio_id AND seat.is_active = TRUE
ON CONFLICT (showtime_id, seat_id) DO NOTHING;