package main.java.database;

import org.mindrot.jbcrypt.BCrypt;

/**
 * TM14 - Secure Password dengan jBCrypt (lib/jbcrypt-0.4.jar).
 *
 * Password Seller TIDAK disimpan dalam bentuk teks asli (plaintext),
 * tapi dalam bentuk hash BCrypt, contoh:
 *   $2a$12$IrUmjQkzS8jcut567R9pB..Z7CEybBarQQtBwwfljqSZX.8Nm5...
 * Panjang hash selalu 60 karakter -> muat di kolom seller.password VARCHAR(64).
 *
 * Hash tidak bisa dikembalikan ke password asli. Saat login, password yang diketik
 * dicek dengan BCrypt.checkpw(password, hash).
 */
public class SecurePassword {
    // gensalt's log_rounds parameter determines the complexity
    // the work factor is 2**log_rounds, and the default is 10
    private static final int LOG_ROUNDS = 12;

    // Hash a password for the first time
    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(LOG_ROUNDS));
    }

    // Check that an unencrypted password matches one that has previously been hashed
    public static boolean check(String candidate, String hashed) {
        if (candidate == null || !isHashed(hashed)) return false;
        return BCrypt.checkpw(candidate, hashed);
    }

    // Apakah teks ini sudah berupa hash BCrypt? ($2a$ / $2b$ / $2y$, panjang 60)
    // Dipakai supaya password yang sudah di-hash tidak di-hash dua kali.
    public static boolean isHashed(String value) {
        return value != null
                && value.length() == 60
                && value.matches("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    }
}
