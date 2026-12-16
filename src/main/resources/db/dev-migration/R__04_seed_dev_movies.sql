INSERT INTO movies (code, title, synopsis, genre, duration_minutes, age_rating, release_date, status, is_active)
VALUES
    ('MOV-001', 'Interstellar: Beyond Horizon', 'Perjalanan melintasi lubang cacing untuk mencari planet baru bagi umat manusia.', 'Sci-Fi', 169, 'R13', '2026-11-01', 'NOW_SHOWING', TRUE),
    ('MOV-002', 'Laskar Pelangi Reborn', 'Kisah perjuangan anak-anak Belitung mengejar mimpi melalui pendidikan.', 'Drama', 125, 'SU', '2026-11-15', 'NOW_SHOWING', TRUE),
    ('MOV-003', 'Dune: Messiah Chronicles', 'Kelanjutan perjalanan Paul Atreides di planet gurun Arrakis.', 'Sci-Fi', 155, 'R13', '2027-01-20', 'COMING_SOON', TRUE)
ON CONFLICT (code) DO NOTHING;