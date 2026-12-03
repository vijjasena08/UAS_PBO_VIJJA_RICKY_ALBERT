package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import main.java.model.Kasir;

/**
 * DAO tabel kasir.
 * Secure Password: password SELALU disimpan sebagai hash BCrypt,
 * login dicek dengan BCrypt.checkpw() (lewat SecurePassword).
 */
public class KasirDAO {

    private Kasir mapRow(ResultSet rs) throws SQLException {
        return new Kasir(rs.getInt("id"), rs.getString("nama"),
                rs.getString("username"), rs.getString("password"));
    }

    // ============ RETRIEVE ============
    public List<Kasir> getAll() throws SQLException {
        List<Kasir> list = new ArrayList<>();
        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM kasir ORDER BY id")) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public Kasir getKasir(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM kasir WHERE id = ?")) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    // ============ LOGIN ============
    // Cari kasir berdasarkan username, lalu cocokkan password dengan hash-nya
    public Kasir login(String username, String password) throws SQLException {
        Kasir kasir = null;
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM kasir WHERE username = ?")) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) kasir = mapRow(rs);
            }
        }
        if (kasir == null) return null;
        return kasir.login(username, password) ? kasir : null;
    }

    // ============ CREATE ============
    public int insert(Kasir k) throws SQLException {
        String hashed = hashIfNeeded(k.getPassword());
        String sql = "INSERT INTO kasir (nama, username, password) VALUES (?, ?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, k.getNama());
            pstmt.setString(2, k.getUsername());
            pstmt.setString(3, hashed);
            pstmt.executeUpdate();
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Gagal mendapatkan id baru.");
                k.setId(keys.getInt("id"));
            }
        }
        k.setPassword(hashed); // object di memori juga hanya menyimpan hash
        return k.getId();
    }

    // ============ UPDATE ============
    public boolean update(Kasir k) throws SQLException {
        String hashed = hashIfNeeded(k.getPassword());
        String sql = "UPDATE kasir SET nama = ?, username = ?, password = ? WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, k.getNama());
            pstmt.setString(2, k.getUsername());
            pstmt.setString(3, hashed);
            pstmt.setInt(4, k.getId());
            k.setPassword(hashed);
            return pstmt.executeUpdate() > 0;
        }
    }

    // ============ DELETE ============
    public boolean delete(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM kasir WHERE id = ?")) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    // Kasir yang sudah pernah membuat pesanan tidak boleh dihapus
    public boolean punyaPesanan(int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT 1 FROM pesanan WHERE kasir_id = ? LIMIT 1")) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean usernameDipakai(String username, int kecualiId) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("SELECT 1 FROM kasir WHERE username = ? AND id <> ?")) {
            pstmt.setString(1, username);
            pstmt.setInt(2, kecualiId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Password yang sudah berupa hash (misal Update tanpa ganti password) tidak di-hash lagi
    private String hashIfNeeded(String password) {
        return SecurePassword.isHashed(password) ? password : SecurePassword.hash(password);
    }
}
