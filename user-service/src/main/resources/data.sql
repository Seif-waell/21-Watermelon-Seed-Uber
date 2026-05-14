INSERT INTO users (name, email, password, phone, role, status, created_at)
VALUES (
           'Admin User',
           'admin@uber.com',
           '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh.i',
           '+201000000000',
           'ADMIN',
           'ACTIVE',
           NOW()
       )
    ON CONFLICT (email) DO UPDATE
                               SET password = EXCLUDED.password,
                               role = EXCLUDED.role;