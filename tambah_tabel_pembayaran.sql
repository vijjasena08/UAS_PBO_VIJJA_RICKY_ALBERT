-- Migrasi: tambah tabel pembayaran (jalankan di database OOP, sebagai user postgres)

CREATE TABLE IF NOT EXISTS pembayaran (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pesanan_id    INTEGER       NOT NULL UNIQUE REFERENCES pesanan(id) ON DELETE CASCADE,
    metode        VARCHAR(20)   NOT NULL,
    jumlah_bayar  NUMERIC(12,0) NOT NULL,
    kembalian     NUMERIC(12,0) NOT NULL DEFAULT 0
);

ALTER TABLE pembayaran OWNER TO "Ricky";

INSERT INTO pembayaran (pesanan_id, metode, jumlah_bayar, kembalian)
SELECT p.id, p.metode_bayar, p.jumlah_bayar, p.kembalian
FROM pesanan p
WHERE NOT EXISTS (SELECT 1 FROM pembayaran b WHERE b.pesanan_id = p.id);
