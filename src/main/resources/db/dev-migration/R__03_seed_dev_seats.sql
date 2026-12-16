INSERT INTO seats (studio_id, row_label, seat_number, seat_type, is_active)
SELECT st.id, seat_data.row_label, seat_data.seat_number, seat_data.seat_type, TRUE
FROM (
    VALUES
        ('CGV-GI', 'STD-01', 'A', 'A1', 'REGULAR'),
        ('CGV-GI', 'STD-01', 'A', 'A2', 'REGULAR'),
        ('CGV-GI', 'STD-01', 'A', 'A3', 'REGULAR'),
        ('CGV-GI', 'STD-01', 'B', 'B1', 'VIP'),
        ('CGV-GI', 'STD-01', 'B', 'B2', 'VIP'),
        ('CGV-GI', 'IMAX-01', 'A', 'A1', 'REGULAR'),
        ('CGV-GI', 'IMAX-01', 'A', 'A2', 'REGULAR'),
        ('XXI-PS', 'PREM-01', 'A', 'A1', 'VIP'),
        ('XXI-PS', 'PREM-01', 'A', 'A2', 'VIP')
) AS seat_data(cinema_code, studio_code, row_label, seat_number, seat_type)
JOIN cinemas c ON c.code = seat_data.cinema_code
JOIN studios st ON st.cinema_id = c.id AND st.code = seat_data.studio_code
ON CONFLICT (studio_id, seat_number) DO NOTHING;