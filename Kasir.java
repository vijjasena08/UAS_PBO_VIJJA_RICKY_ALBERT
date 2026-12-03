package main.java.model;

import java.util.regex.Pattern;

import main.java.database.SecurePassword;

/**
 * Kasir = user yang login ke aplikasi.
 * Password disimpan di database dalam bentuk HASH BCrypt (Secure Password).
 */
public class Kasir {
    private int id;
    private String nama;
    private String username;
    private String password; // berisi password asli SEBELUM disimpan, hash SESUDAH disimpan

    public Kasir(int id, String nama, String username, String password) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.password = password;
    }

    public Kasir(String nama, String username, String password) {
        this(0, nama, username, password);
    }

    public void setId(int id) { this.id = id; }
    public void setNama(String nama) { this.nama = nama; }
    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }

    public int getId() { return id; }
    public String getNama() { return nama; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }

    // Strict RFC 5322 compliance pattern
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^-]+(?:\\.[a-zA-Z0-9_!#$%&'*+/=?`{|}~^-]+)*" +
            "@[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)*$");
    // Requirements: 8-20 chars, 1 digit, 1 lowercase, 1 uppercase, 1 special char, no spaces
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&-+=()])(?=\\S+$).{8,20}$");

    public static boolean isValidUsername(String username) {
        return username != null && username.length() <= 50 && EMAIL_PATTERN.matcher(username).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && PASSWORD_PATTERN.matcher(password).matches();
    }

    // Login sesuai class diagram: username harus sama, password dicek dengan hash BCrypt
    public boolean login(String user, String pw) {
        return user != null && user.equals(username) && SecurePassword.check(pw, password);
    }

    // Dipanggil SEBELUM password di-hash
    public boolean validate() {
        return nama != null && !nama.isBlank()
                && isValidUsername(username) && isValidPassword(password);
    }

    @Override
    public String toString() {
        return nama;
    }
}
