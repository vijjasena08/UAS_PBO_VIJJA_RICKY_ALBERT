-- =====================================================================
-- STRUK RUMAH SEJOLI - Setup database PostgreSQL (pgAdmin 4)
--
-- LANGKAH:
-- 1. GANTI 'GANTI_PASSWORD_RICKY' di bawah dengan password pilihanmu
--    (ini password user "Ricky" yang dipakai aplikasi Java & VS Code).
-- 2. Di pgAdmin, buat database dulu (sekali saja):
--      klik kanan Databases -> Create -> Database -> Name: OOP -> Owner: Ricky
--    (kalau Ricky belum ada, jalankan skrip ini dulu; lalu buat database-nya.)
-- 3. Klik kanan database OOP -> Query Tool -> buka file ini -> F5.
--
-- Tabel yang dibuat (sesuai diagram class):
--   kasir          : user login kasir (password = hash BCrypt)
--   menu           : parent  (nama, harga, kategori)            -> class Menu
--   makanan        : child   (jenis)  makanan_id = menu.id      -> class Makanan
--   minuman        : child   (suhu)   minuman_id = menu.id      -> class Minuman
--   pesanan        : header struk (berisi data Pelanggan) -> class Pesanan
--   pembayaran     : 1 pembayaran per pesanan (metode, jumlah bayar, kembalian) -> class Pembayaran
--   pesanan_detail : item di dalam pesanan (1..* Menu)           -> ArrayList<Menu>
--
-- PERINGATAN: skrip ini MENGHAPUS lalu membuat ulang tabel di atas.
-- =====================================================================

-- ---------- 1. ROLE untuk aplikasi (user Ricky) ----------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'Ricky') THEN
        CREATE ROLE "Ricky" LOGIN PASSWORD 'GANTI_PASSWORD_RICKY';
    END IF;
END
$$;

-- ---------- 2. HAPUS TABEL LAMA ----------
DROP TABLE IF EXISTS pembayaran;
DROP TABLE IF EXISTS pesanan_detail;
DROP TABLE IF EXISTS pesanan;
DROP TABLE IF EXISTS makanan;
DROP TABLE IF EXISTS minuman;
DROP TABLE IF EXISTS menu;
DROP TABLE IF EXISTS kasir;

-- ---------- 3. BUAT TABEL ----------
CREATE TABLE kasir (
    id        INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama      VARCHAR(50)  NOT NULL,
    username  VARCHAR(50)  NOT NULL UNIQUE,
    password  VARCHAR(64)  NOT NULL          -- hash BCrypt (60 karakter)
);

CREATE TABLE menu (
    id        INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama      VARCHAR(50)    NOT NULL,
    harga     NUMERIC(12,0)  NOT NULL CHECK (harga > 0),
    kategori  VARCHAR(10)    NOT NULL        -- 'Makanan' / 'Minuman'
);

CREATE TABLE makanan (
    makanan_id INTEGER PRIMARY KEY REFERENCES menu(id) ON DELETE CASCADE,
    jenis      VARCHAR(30) NOT NULL          -- Nasi, Mie, ...
);

CREATE TABLE minuman (
    minuman_id INTEGER PRIMARY KEY REFERENCES menu(id) ON DELETE CASCADE,
    suhu       VARCHAR(10) NOT NULL          -- Dingin / Panas
);

CREATE TABLE pesanan (
    id              INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    no_struk        VARCHAR(20)   NOT NULL UNIQUE,   -- RMSJ + yyyyMMdd + 4 digit
    sales_no        VARCHAR(30)   NOT NULL,
    nama_toko       VARCHAR(50)   NOT NULL,
    tanggal         TIMESTAMP     NOT NULL,
    kasir_id        INTEGER       NOT NULL REFERENCES kasir(id),
    nama_pelanggan  VARCHAR(50)   NOT NULL,
    no_meja         INTEGER       NOT NULL,
    tipe_pesanan    VARCHAR(10)   NOT NULL,          -- DINE IN / TAKE AWAY
    metode_bayar    VARCHAR(20)   NOT NULL,          -- QRIS MANDIRI / TUNAI / DEBIT
    jumlah_bayar    NUMERIC(12,0) NOT NULL,
    kembalian       NUMERIC(12,0) NOT NULL DEFAULT 0
);

-- Pembayaran: 1 pesanan = 1 pembayaran (pesanan_id UNIQUE)
CREATE TABLE pembayaran (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pesanan_id    INTEGER       NOT NULL UNIQUE REFERENCES pesanan(id) ON DELETE CASCADE,
    metode        VARCHAR(20)   NOT NULL,          -- QRIS / TUNAI / DEBIT
    jumlah_bayar  NUMERIC(12,0) NOT NULL,
    kembalian     NUMERIC(12,0) NOT NULL DEFAULT 0
);

-- nama & harga disalin dari menu saat pesanan dibuat, supaya struk lama
-- tetap benar walaupun harga menu nanti diubah
CREATE TABLE pesanan_detail (
    id          INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pesanan_id  INTEGER       NOT NULL REFERENCES pesanan(id) ON DELETE CASCADE,
    menu_id     INTEGER       NOT NULL REFERENCES menu(id),
    nama        VARCHAR(50)   NOT NULL,
    harga       NUMERIC(12,0) NOT NULL,
    jumlah      INTEGER       NOT NULL CHECK (jumlah > 0)
);

-- ---------- 4. HAK AKSES: tabel dimiliki user Ricky ----------
ALTER TABLE kasir          OWNER TO "Ricky";
ALTER TABLE menu           OWNER TO "Ricky";
ALTER TABLE makanan        OWNER TO "Ricky";
ALTER TABLE minuman        OWNER TO "Ricky";
ALTER TABLE pesanan        OWNER TO "Ricky";
ALTER TABLE pembayaran     OWNER TO "Ricky";
ALTER TABLE pesanan_detail OWNER TO "Ricky";

-- ---------- 5. DATA AWAL: akun login kasir ----------
-- Password sudah di-hash BCrypt (cost 12), jadi yang tersimpan bukan teks asli:
--   kasir@rumahsejoli.com / Sejoli@2026
--   ricky@rumahsejoli.com / Ricky@2026
INSERT INTO kasir (nama, username, password) VALUES
('Kasir PC',     'kasir@rumahsejoli.com', '$2a$12$ZYka/XVHC8DgSz/3v9dJtuXbqep4UGz7q/7R68ktNwIt/oUvChWhy'),
('Ricky Xandro', 'ricky@rumahsejoli.com', '$2a$12$lsipa93eP076hqtRwpHtaumuQENwMiyQpNv5mEfnKeemlMy.3WacC');

-- ---------- 6. DATA AWAL: menu (sama dengan isiMenuAwal() di versi CLI) ----------
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Nasi Gunting Ayam Jahe', 42000, 'Makanan') RETURNING id)
INSERT INTO makanan SELECT id, 'Nasi' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Nasi Lemak Ayam Gulai', 45000, 'Makanan') RETURNING id)
INSERT INTO makanan SELECT id, 'Nasi' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Nasi Ayam Gunting Kari', 42000, 'Makanan') RETURNING id)
INSERT INTO makanan SELECT id, 'Nasi' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Mie Ayam', 32000, 'Makanan') RETURNING id)
INSERT INTO makanan SELECT id, 'Mie' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Mee Pok', 38000, 'Makanan') RETURNING id)
INSERT INTO makanan SELECT id, 'Mie' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Chilli Pan Mee', 38000, 'Makanan') RETURNING id)
INSERT INTO makanan SELECT id, 'Mie' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Teh O Dingin', 8000, 'Minuman') RETURNING id)
INSERT INTO minuman SELECT id, 'Dingin' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Yuenyeung Dingin', 25000, 'Minuman') RETURNING id)
INSERT INTO minuman SELECT id, 'Dingin' FROM m;
WITH m AS (INSERT INTO menu (nama, harga, kategori) VALUES ('Milo Dinosaurus Dingin', 23000, 'Minuman') RETURNING id)
INSERT INTO minuman SELECT id, 'Dingin' FROM m;

-- ---------- 7. CEK HASIL ----------
SELECT m.id, m.nama, m.harga, m.kategori, mk.jenis, mn.suhu
FROM menu m
LEFT JOIN makanan mk ON mk.makanan_id = m.id
LEFT JOIN minuman mn ON mn.minuman_id = m.id
ORDER BY m.id;
