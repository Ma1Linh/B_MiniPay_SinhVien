package vn.phenikaa.minipay.core;

import java.text.Normalizer;
import java.util.regex.Pattern;

/** v1 — V04: chuẩn hóa NFC, giới hạn độ dài, cấm ký tự điều khiển, danh sách trắng bằng matches(). */
public final class Validators {
    private Validators() { }

    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_PAGE = 10_000;

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,32}");
    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9-]{8,36}");

    public static String canonical(String s, int maxLen, boolean allowNewlines) {
        if (s == null) throw new IllegalArgumentException("null");
        String n = Normalizer.normalize(s, Normalizer.Form.NFC);
        if (n.length() > maxLen) throw new IllegalArgumentException("too long");
        for (int i = 0; i < n.length();) {
            int ch = n.codePointAt(i);
            i += Character.charCount(ch);
            if (allowNewlines && (ch == '\n' || ch == '\r')) continue;
            if (Character.isISOControl(ch) || Character.getType(ch) == Character.FORMAT)
                throw new IllegalArgumentException("control character");
        }
        return n;
    }

    public static String username(String s) {
        String n = canonical(s, 32, false);
        if (!USERNAME.matcher(n).matches()) throw new IllegalArgumentException("bad username");
        return n;
    }

    public static String memo(String s) {
        return s == null ? "" : canonical(s, 140, false);
    }

    public static String requestId(String s) {
        String n = canonical(s, 36, false);
        if (!REQUEST_ID.matcher(n).matches()) throw new IllegalArgumentException("bad request id");
        return n;
    }

    public static String keyword(String s) {
        return s == null ? "" : canonical(s, 64, false);
    }

    public static int page(int p) {
        if (p < 0 || p > MAX_PAGE) throw new IllegalArgumentException("bad page");
        return p;
    }

    public static int pageSize(int n) {
        if (n < 1 || n > MAX_PAGE_SIZE) throw new IllegalArgumentException("bad page size");
        return n;
    }

    public static void password(char[] pw, String username) { /* V07: để Lab sau */ }
}