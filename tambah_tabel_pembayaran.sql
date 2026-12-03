-- =====================================================================
-- MIGRASI: tambah tabel pembayaran (sesuai class diagram: Pesanan 1 — 1 Pembayaran)
--
-- Aman dijalankan di database yang SUDAH berisi data:
--  - tabel pembayaran dibuat hanya kalau belum ada
--  - data pembayaran lama dipindahkan dari kolom di tabel pesanan
--  - kolom metode_bayar, jumlah_bayar, kembalian di pesanan TIDAK dihapus
--    (supaya aplikasi yang sekarang tetap jalan)
--
-- Cara: pgAdmin -> klik kanan database OOP -> Query Tool -> buka file ini -> F5
-- =====================================================================

CREATE TABLE IF NOT EXISTS pembayaran (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pesanan_id    INTEGER       NOT NULL UNIQUE REFERENCES pesanan(id) ON DELETE CASCADE,
    metode        VARCHAR(20)   NOT NULL,          -- QRIS / TUNAI / DEBIT
    jumlah_bayar  NUMERIC(12,0) NOT NULL,
    kembalian     NUMERIC(12,0) NOT NULL DEFAULT 0
);

ALTER TABLE pembayaran OWNER TO "Ricky";

-- Pindahkan data pembayaran yang sudah ada di pesanan (hanya yang belum dipindah)
INSERT INTO pembayaran (pesanan_id, metode, jumlah_bayar, kembalian)
SELECT p.id, p.metode_bayar, p.jumlah_bayar, p.kembalian
FROM pesanan p
WHERE NOT EXISTS (SELECT 1 FROM pembayaran b WHERE b.pesanan_id = p.id);

-- Cek hasil
SELECT p.no_struk, b.metode, b.jumlah_bayar, b.kembalian
FROM pembayaran b JOIN pesanan p ON p.id = b.pesanan_id
ORDER BY p.id;
