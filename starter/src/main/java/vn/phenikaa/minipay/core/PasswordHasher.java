package vn.phenikaa.minipay.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** v0 — V07 (CWE-916, CWE-328): SHA-1 không muối, nhanh, tra bảng cầu vồng được; so sánh chuỗi không phải thời gian hằng. */
public final class PasswordHasher {
    private PasswordHasher() { }
    public static final int ITERATIONS = 1;

    public static String hash(char[] password) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-1").digest(new String(password).getBytes(StandardCharsets.UTF_8));   // V07
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean verify(char[] password, String stored) {
        return stored != null && hash(password).equals(stored);   // V07: không phải so sánh thời gian hằng
    }
}
