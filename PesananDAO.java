package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import main.java.model.Kasir;
import main.java.model.Makanan;
import main.java.model.Menu;
import main.java.model.Minuman;
import main.java.model.Pelanggan;
import main.java.model.Pembayaran;
import main.java.model.Pesanan;

/**
 * DAO Pesanan (ASSOCIATION):
 *   pesanan        -> 1 Kasir, 1 Pelanggan, 1 Pembayaran
 *   pesanan_detail -> 1..* Menu (Makanan / Minuman)
 * Saat dibaca, id kasir & menu diubah kembali menjadi OBJECT Kasir dan Makanan/Minuman.
 */
public class PesananDAO {
    private final KasirDAO kasirDAO = new KasirDAO();

    // ============ RETRIEVE ============
    public List<Pesanan> getAll() throws SQLException {
        List<Pesanan> list = new ArrayList<>();
        Map<Integer, Kasir> cacheKasir = new HashMap<>();

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT * FROM pesanan ORDER BY tanggal DESC, id DESC")) {
                while (rs.next()) {
                    Pelanggan pl = new Pelanggan(rs.getString("nama_pelanggan"),
                            rs.getInt("no_meja"), rs.getString("tipe_pesanan"));
                    Pembayaran pb = new Pembayaran(rs.getString("metode_bayar"), rs.getDouble("jumlah_bayar"));
                    pb.setKembalian(rs.getDouble("kembalian"));

                    int kasirId = rs.getInt("kasir_id");
                    if (!cacheKasir.containsKey(kasirId)) cacheKasir.put(kasirId, kasirDAO.getKasir(kasirId));

                    Pesanan p = new Pesanan(rs.getString("no_struk"), rs.getString("sales_no"),
                            rs.getString("nama_toko"), rs.getTimestamp("tanggal").toLocalDateTime(),
                            cacheKasir.get(kasirId), pl, pb);
                    p.setId(rs.getInt("id"));
                    list.add(p);
                }
            }

            // Isi listMenu tiap pesanan dari pesanan_detail (+ jenis/suhu dari tabel child)
            String sqlDetail = "SELECT d.*, m.kategori, mk.jenis, mn.suhu "
                             + "FROM pesanan_detail d "
                             + "JOIN menu m ON m.id = d.menu_id "
                             + "LEFT JOIN makanan mk ON mk.makanan_id = d.menu_id "
                             + "LEFT JOIN minuman mn ON mn.minuman_id = d.menu_id "
                             + "WHERE d.pesanan_id = ? ORDER BY d.id";
            try (PreparedStatement pstmt = conn.prepareStatement(sqlDetail)) {
                for (Pesanan p : list) {
                    pstmt.setInt(1, p.getId());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        while (rs.next()) {
                            Menu m;
                            if ("Minuman".equals(rs.getString("kategori"))) {
                                m = new Minuman(rs.getInt("menu_id"), rs.getString("nama"),
                                        rs.getDouble("harga"), rs.getInt("jumlah"), rs.getString("suhu"));
                            } else {
                                m = new Makanan(rs.getInt("menu_id"), rs.getString("nama"),
                                        rs.getDouble("harga"), rs.getInt("jumlah"), rs.getString("jenis"));
                            }
                            p.getListMenu().add(m);
                        }
                    }
                    p.hitungGrandTotal();
                }
            }
        }
        return list;
    }

    // ============ CREATE ============
    // Simpan header pesanan + semua item dalam 1 transaksi
    public int insert(Pesanan p) throws SQLException {
        String sqlPesanan = "INSERT INTO pesanan (no_struk, sales_no, nama_toko, tanggal, kasir_id, "
                + "nama_pelanggan, no_meja, tipe_pesanan, metode_bayar, jumlah_bayar, kembalian) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String sqlDetail = "INSERT INTO pesanan_detail (pesanan_id, menu_id, nama, harga, jumlah) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int newId;
                try (PreparedStatement pstmt = conn.prepareStatement(sqlPesanan, Statement.RETURN_GENERATED_KEYS)) {
                    pstmt.setString(1, p.getNoStruk());
                    pstmt.setString(2, p.getSalesNo());
                    pstmt.setString(3, p.getNamaToko());
                    pstmt.setTimestamp(4, Timestamp.valueOf(p.getTanggal()));
                    pstmt.setInt(5, p.getKasir().getId());
                    pstmt.setString(6, p.getPelanggan().getNama());
                    pstmt.setInt(7, p.getPelanggan().getNoMeja());
                    pstmt.setString(8, p.getPelanggan().getTipePesanan());
                    pstmt.setString(9, p.getPembayaran().getMetode());
                    pstmt.setDouble(10, p.getPembayaran().getJumlahBayar());
                    pstmt.setDouble(11, p.getPembayaran().getKembalian());
                    pstmt.executeUpdate();
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Gagal mendapatkan id baru.");
                        newId = keys.getInt("id");
                    }
                }
                try (PreparedStatement pstmt = conn.prepareStatement(sqlDetail)) {
                    for (Menu m : p.getListMenu()) {
                        pstmt.setInt(1, newId);
                        pstmt.setInt(2, m.getId());
                        pstmt.setString(3, m.getNama());
                        pstmt.setDouble(4, m.getHarga());
                        pstmt.setInt(5, m.getJumlah());
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                }
                conn.commit();
                p.setId(newId);
                return newId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // ============ DELETE ============ (detail ikut terhapus karena ON DELETE CASCADE)
    public boolean delete(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM pesanan WHERE id = ?")) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    /**
     * No struk otomatis seperti versi CLI: "RMSJ" + yyyyMMdd + 4 digit urut hari itu.
     * Contoh: RMSJ202611180001
     */
    public String generateNoStruk() throws SQLException {
        String prefix = "RMSJ" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int next = 1;
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     "SELECT no_struk FROM pesanan WHERE no_struk LIKE ? ORDER BY no_struk DESC LIMIT 1")) {
            pstmt.setString(1, prefix + "%");
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) next = Integer.parseInt(rs.getString(1).substring(prefix.length())) + 1;
            }
        }
        return prefix + String.format("%04d", next);
    }
}
