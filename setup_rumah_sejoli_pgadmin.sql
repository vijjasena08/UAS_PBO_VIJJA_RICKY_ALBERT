-- Setup database Rumah Sejoli (pgAdmin, Query Tool, database OOP).
-- Jalankan di database baru/kosong. Ganti GANTI_PASSWORD_RICKY dulu.

-- 1. Role aplikasi (user Ricky)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'Ricky') THEN
        CREATE ROLE "Ricky" LOGIN PASSWORD 'GANTI_PASSWORD_RICKY';
    END IF;
END
$$;

-- 2. Tabel
CREATE TABLE kasir (
    id        INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama      VARCHAR(50) NOT NULL,
    username  VARCHAR(50) NOT NULL UNIQUE,
    password  VARCHAR(64) NOT NULL              -- hash BCrypt
);

CREATE TABLE menu (
    id        INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama      VARCHAR(50)   NOT NULL,
    harga     NUMERIC(12,0) NOT NULL CHECK (harga > 0),
    kategori  VARCHAR(10)   NOT NULL            -- Makanan / Minuman
);

CREATE TABLE makanan (
    makanan_id INTEGER PRIMARY KEY REFERENCES menu(id) ON DELETE CASCADE,
    jenis      VARCHAR(30) NOT NULL
);

CREATE TABLE minuman (
    minuman_id INTEGER PRIMARY KEY REFERENCES menu(id) ON DELETE CASCADE,
    suhu       VARCHAR(10) NOT NULL
);

CREATE TABLE pesanan (
    id              INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    no_struk        VARCHAR(20)   NOT NULL UNIQUE,
    sales_no        VARCHAR(30)   NOT NULL,
    nama_toko       VARCHAR(50)   NOT NULL,
    tanggal         TIMESTAMP     NOT NULL,
    kasir_id        INTEGER       NOT NULL REFERENCES kasir(id),
    nama_pelanggan  VARCHAR(50)   NOT NULL,
    no_meja         INTEGER       NOT NULL,
    tipe_pesanan    VARCHAR(10)   NOT NULL,
    metode_bayar    VARCHAR(20)   NOT NULL,
    jumlah_bayar    NUMERIC(12,0) NOT NULL,
    kembalian       NUMERIC(12,0) NOT NULL DEFAULT 0
);

CREATE TABLE pembayaran (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pesanan_id    INTEGER       NOT NULL UNIQUE REFERENCES pesanan(id) ON DELETE CASCADE,
    metode        VARCHAR(20)   NOT NULL,
    jumlah_bayar  NUMERIC(12,0) NOT NULL,
    kembalian     NUMERIC(12,0) NOT NULL DEFAULT 0
);

CREATE TABLE pesanan_detail (
    id          INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pesanan_id  INTEGER       NOT NULL REFERENCES pesanan(id) ON DELETE CASCADE,
    menu_id     INTEGER       NOT NULL REFERENCES menu(id),
    nama        VARCHAR(50)   NOT NULL,
    harga       NUMERIC(12,0) NOT NULL,
    jumlah      INTEGER       NOT NULL CHECK (jumlah > 0)
);

-- 3. Hak akses
ALTER TABLE kasir          OWNER TO "Ricky";
ALTER TABLE menu           OWNER TO "Ricky";
ALTER TABLE makanan        OWNER TO "Ricky";
ALTER TABLE minuman        OWNER TO "Ricky";
ALTER TABLE pesanan        OWNER TO "Ricky";
ALTER TABLE pembayaran     OWNER TO "Ricky";
ALTER TABLE pesanan_detail OWNER TO "Ricky";

-- 4. Data awal: akun kasir (password hash BCrypt)
--    kasir@rumahsejoli.com / Sejoli@2026
--    ricky@rumahsejoli.com / Ricky@2026
INSERT INTO kasir (nama, username, password) VALUES
('Kasir PC',     'kasir@rumahsejoli.com', '$2a$12$ZYka/XVHC8DgSz/3v9dJtuXbqep4UGz7q/7R68ktNwIt/oUvChWhy'),
('Ricky Xandro', 'ricky@rumahsejoli.com', '$2a$12$lsipa93eP076hqtRwpHtaumuQENwMiyQpNv5mEfnKeemlMy.3WacC');

-- 5. Data awal: menu
INSERT INTO menu (nama, harga, kategori) VALUES
('Nasi Gunting Ayam Jahe', 42000, 'Makanan'), ('Nasi Lemak Ayam Gulai', 45000, 'Makanan'),
('Nasi Ayam Gunting Kari', 42000, 'Makanan'), ('Mie Ayam', 32000, 'Makanan'),
('Mee Pok', 38000, 'Makanan'), ('Chilli Pan Mee', 38000, 'Makanan'),
('Teh O Dingin', 8000, 'Minuman'), ('Yuenyeung Dingin', 25000, 'Minuman'),
('Milo Dinosaurus Dingin', 23000, 'Minuman');

INSERT INTO makanan (makanan_id, jenis)
SELECT id, CASE WHEN nama LIKE 'Nasi%' THEN 'Nasi' ELSE 'Mie' END FROM menu WHERE kategori = 'Makanan';

INSERT INTO minuman (minuman_id, suhu)
SELECT id, 'Dingin' FROM menu WHERE kategori = 'Minuman';
