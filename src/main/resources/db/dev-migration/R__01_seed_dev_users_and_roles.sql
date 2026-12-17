INSERT INTO users (username, full_name, email, phone, password_hash, is_active)
VALUES
    ('super.admin', 'Super Admin', 'superadmin@kodacinema.local', '081100000000', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('admin.cinema', 'Admin Cinema', 'admin@kodacinema.local', '081100000001', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('cust.rizal', 'Rizal Kadamong', 'rizal@kodacinema.local', '081100000002', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE),
    ('cust.nadia', 'Nadia Putri', 'nadia@kodacinema.local', '081100000003', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', TRUE)
ON CONFLICT (username) DO UPDATE
SET password_hash = EXCLUDED.password_hash;

-- Bersihkan relasi hanya untuk user seed agar role user lain tidak ikut terhapus
DELETE FROM user_roles
WHERE user_id IN (
    SELECT id FROM users
    WHERE username IN ('super.admin', 'admin.cinema', 'cust.rizal', 'cust.nadia')
);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON (
    (u.username = 'super.admin' AND r.code = 'SUPER_ADMIN') OR
    (u.username = 'admin.cinema' AND r.code = 'CINEMA_ADMIN') OR
    (u.username IN ('cust.rizal', 'cust.nadia') AND r.code = 'CUSTOMER')
)
ON CONFLICT (user_id, role_id) DO NOTHING;