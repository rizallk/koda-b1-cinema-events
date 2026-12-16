INSERT INTO cinemas (code, name, city, address, phone, is_active)
VALUES
    ('CGV-GI', 'CGV Grand Indonesia', 'Jakarta Pusat', 'Jl. M.H. Thamrin No.1, Menteng, Jakarta Pusat', '021-23580000', TRUE),
    ('XXI-PS', 'Cinema XXI Plaza Senayan', 'Jakarta Pusat', 'Jl. Asia Afrika No.8, Gelora, Tanah Abang, Jakarta Pusat', '021-5725555', TRUE),
    ('XXI-MTC', 'Cinema XXI Mantos 3', 'Manado', 'Jl. Piere Tendean Boulevard, Sario, Manado', '0431-888123', TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO studios (cinema_id, code, name, studio_type, capacity, is_active)
SELECT c.id, s.code, s.name, s.studio_type, s.capacity, TRUE
FROM (
    VALUES
        ('CGV-GI', 'STD-01', 'Studio 1 Regular', 'REGULAR', 120),
        ('CGV-GI', 'IMAX-01', 'IMAX Experience 1', 'IMAX', 200),
        ('XXI-PS', 'PREM-01', 'The Premiere 1', 'PREMIERE', 40),
        ('XXI-MTC', 'STD-01', 'Studio 1', 'REGULAR', 100)
) AS s(cinema_code, code, name, studio_type, capacity)
JOIN cinemas c ON c.code = s.cinema_code
ON CONFLICT (cinema_id, code) DO NOTHING;