package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import main.java.model.Makanan;
import main.java.model.Menu;
import main.java.model.Minuman;

/**
 * DAO untuk Menu dengan INHERITANCE (joined table):
 *   menu (parent)  ->  makanan (child, jenis)  /  minuman (child, suhu)
 */
public class MenuDAO {

    // LEFT JOIN supaya data parent tetap muncul walaupun child-nya belum ada
    private static final String SELECT_JOIN =
              "SELECT m.*, mk.jenis, mn.suhu "
            + "FROM menu m "
            + "LEFT JOIN makanan mk ON mk.makanan_id = m.id "
            + "LEFT JOIN minuman mn ON mn.minuman_id = m.id ";

    // Ubah 1 baris hasil query menjadi object Makanan / Minuman (sesuai kategori)
    private Menu mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String nama = rs.getString("nama");
        double harga = rs.getDouble("harga");
        if ("Minuman".equals(rs.getString("kategori"))) {
            return new Minuman(id, nama, harga, 0, rs.getString("suhu"));
        }
        return new Makanan(id, nama, harga, 0, rs.getString("jenis"));
    }

    // ============ RETRIEVE ============
    public List<Menu> getAll() throws SQLException {
        List<Menu> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(SELECT_JOIN + "ORDER BY m.kategori, m.id")) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public Menu getMenu(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(SELECT_JOIN + "WHERE m.id = ?")) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    // ============ CREATE ============
    // Insert ke tabel menu dulu, ambil id-nya, lalu insert ke tabel child.
    public int insert(Menu m) throws SQLException {
        String sql = "INSERT INTO menu (nama, harga, kategori) VALUES (?, ?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false); // parent + child harus sama-sama berhasil
            try {
                int newId;
                try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    pstmt.setString(1, m.getNama());
                    pstmt.setDouble(2, m.getHarga());
                    pstmt.setString(3, m.getKategori());
                    pstmt.executeUpdate();
                    try (ResultSet keys = pstmt.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Gagal mendapatkan id baru.");
                        newId = keys.getInt("id");
                    }
                }
                insertChild(conn, newId, m);
                conn.commit();
                m.setId(newId);
                return newId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // ============ UPDATE ============
    // Update parent, hapus child lama, insert child baru (kategori bisa berubah)
    public boolean update(Menu m) throws SQLException {
        String sql = "UPDATE menu SET nama = ?, harga = ?, kategori = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int affected;
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, m.getNama());
                    pstmt.setDouble(2, m.getHarga());
                    pstmt.setString(3, m.getKategori());
                    pstmt.setInt(4, m.getId());
                    affected = pstmt.executeUpdate();
                }
                deleteChild(conn, m.getId());
                insertChild(conn, m.getId(), m);
                conn.commit();
                return affected > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // ============ DELETE ============
    public boolean delete(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                deleteChild(conn, id);
                int affected;
                try (PreparedStatement pstmt = conn.prepareStatement("DELETE FROM menu WHERE id = ?")) {
                    pstmt.setInt(1, id);
                    affected = pstmt.executeUpdate();
                }
                conn.commit();
                return affected > 0;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Menu yang sudah pernah dipesan tidak boleh dihapus (riwayat struk tetap utuh)
    public boolean pernahDipesan(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT 1 FROM pesanan_detail WHERE menu_id = ? LIMIT 1")) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ============ Helper ============
    private void insertChild(Connection conn, int id, Menu m) throws SQLException {
        if (m instanceof Makanan) {
            try (PreparedStatement pstmt = conn.prepareStatement("INSERT INTO makanan (makanan_id, jenis) VALUES (?, ?)")) {
                pstmt.setInt(1, id);
                pstmt.setString(2, ((Makanan) m).getJenis());
                pstmt.executeUpdate();
            }
        } else if (m instanceof Minuman) {
            try (PreparedStatement pstmt = conn.prepareStatement("INSERT INTO minuman (minuman_id, suhu) VALUES (?, ?)")) {
                pstmt.setInt(1, id);
                pstmt.setString(2, ((Minuman) m).getSuhu());
                pstmt.executeUpdate();
            }
        }
    }

    private void deleteChild(Connection conn, int id) throws SQLException {
        try (PreparedStatement a = conn.prepareStatement("DELETE FROM makanan WHERE makanan_id = ?");
             PreparedStatement b = conn.prepareStatement("DELETE FROM minuman WHERE minuman_id = ?")) {
            a.setInt(1, id);
            a.executeUpdate();
            b.setInt(1, id);
            b.executeUpdate();
        }
    }
}
