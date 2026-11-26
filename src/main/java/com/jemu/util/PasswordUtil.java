package com.jemu.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Utilitas keamanan kata sandi berbasis PBKDF2WithHmacSHA256 dengan salt acak.
 * Format penyimpanan: {@code iterasi:saltBase64:hashBase64}.
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int DEFAULT_ITERATIONS = 65_536;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordUtil() {
        // Kelas utilitas tidak untuk diinstansiasi
    }

    /**
     * Menghasilkan hash PBKDF2WithHmacSHA256 bersalt dari password teks biasa.
     *
     * @param plainPassword password asli (tidak boleh null/kosong)
     * @return string berformat {@code iterasi:saltBase64:hashBase64}
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Password tidak boleh kosong.");
        }
        return hashPassword(plainPassword.toCharArray());
    }

    /**
     * Menghasilkan hash PBKDF2WithHmacSHA256 bersalt dari array karakter password.
     */
    public static String hashPassword(char[] plainPassword) {
        if (plainPassword == null || plainPassword.length == 0) {
            throw new IllegalArgumentException("Password tidak boleh kosong.");
        }
        boolean allWhitespace = true;
        for (char c : plainPassword) {
            if (!Character.isWhitespace(c)) {
                allWhitespace = false;
                break;
            }
        }
        if (allWhitespace) {
            throw new IllegalArgumentException("Password tidak boleh hanya berisi spasi.");
        }

        byte[] salt = new byte[SALT_LENGTH_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        char[] copy = Arrays.copyOf(plainPassword, plainPassword.length);
        byte[] hash = pbkdf2(copy, salt, DEFAULT_ITERATIONS, KEY_LENGTH_BITS);

        String saltB64 = Base64.getEncoder().encodeToString(salt);
        String hashB64 = Base64.getEncoder().encodeToString(hash);
        return DEFAULT_ITERATIONS + ":" + saltB64 + ":" + hashB64;
    }

    /**
     * Memverifikasi kecocokan password teks biasa terhadap hash tersimpan secara constant-time.
     */
    public static boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            return false;
        }
        return verifyPassword(plainPassword.toCharArray(), storedHash);
    }

    /**
     * Memverifikasi kecocokan array karakter password terhadap hash tersimpan secara constant-time.
     */
    public static boolean verifyPassword(char[] plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.length == 0 || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        String[] parts = storedHash.split(":");
        if (parts.length != 3) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] expectedHash = Base64.getDecoder().decode(parts[2]);

            char[] copy = Arrays.copyOf(plainPassword, plainPassword.length);
            byte[] actualHash = pbkdf2(copy, salt, iterations, expectedHash.length * 8);
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyLengthBits) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLengthBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("Gagal memproses hashing password dengan " + ALGORITHM, ex);
        } finally {
            spec.clearPassword();
            Arrays.fill(password, '\0');
        }
    }
}
