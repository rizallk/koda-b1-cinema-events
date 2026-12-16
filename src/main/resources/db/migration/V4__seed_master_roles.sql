INSERT INTO roles (code, name, description)
VALUES
    ('CUSTOMER', 'Customer', 'Pengguna umum yang dapat melihat daftar bioskop, studio, dan kursi'),
    ('ADMIN', 'Cinema Administrator', 'Administrator yang mengelola data bioskop, studio, dan konfigurasi kursi')
ON CONFLICT (code) DO NOTHING;