package com.example.personalexpensetracker.utils;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Passwords are never stored as plain text.
 * PBKDF2 with a random salt is used and the algorithm, iteration count,
 * salt and hash are stored together so verification always uses the
 * same parameters.
 */
public final class PasswordUtils {

    private static final int ITERATIONS = 150000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_LENGTH_BYTES = 16;

    private PasswordUtils() {
    }

    public static String hashPassword(String password) {
        String algorithm = "PBKDF2WithHmacSHA256";
        String tag = "sha256";
        try {
            SecretKeyFactory.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            algorithm = "PBKDF2WithHmacSHA1";
            tag = "sha1";
        }

        byte[] salt = new byte[SALT_LENGTH_BYTES];
        new SecureRandom().nextBytes(salt);
        byte[] hash = deriveKey(password, salt, ITERATIONS, algorithm);

        return tag + "$" + ITERATIONS + "$"
                + Base64.encodeToString(salt, Base64.NO_WRAP) + "$"
                + Base64.encodeToString(hash, Base64.NO_WRAP);
    }

    public static boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }
        try {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4) {
                return false;
            }

            String algorithm;
            if ("sha256".equals(parts[0])) {
                algorithm = "PBKDF2WithHmacSHA256";
            } else if ("sha1".equals(parts[0])) {
                algorithm = "PBKDF2WithHmacSHA1";
            } else {
                return false;
            }

            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.decode(parts[2], Base64.NO_WRAP);
            byte[] expected = Base64.decode(parts[3], Base64.NO_WRAP);
            byte[] actual = deriveKey(password, salt, iterations, algorithm);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException | NullPointerException e) {
            return false;
        }
    }

    private static byte[] deriveKey(String password, byte[] salt, int iterations, String algorithm) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(algorithm);
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Password hashing is unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
