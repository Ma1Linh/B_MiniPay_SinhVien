package vn.phenikaa.minipay.core;

import java.text.Normalizer;
import java.util.regex.Pattern;

/** Canonical input checks shared by web, CLI and service entry points. */
public final class Validators {
    private Validators() { }

    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_PAGE = 10_000;

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,32}");
    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9-]{8,36}");

    public static String canonical(String s, int maxLen, boolean allowNewlines) {
        if (s == null) throw new IllegalArgumentException("value required");
        String n = Normalizer.normalize(s, Normalizer.Form.NFC);
        if (n.length() > maxLen) throw new IllegalArgumentException("too long");
        for (int i = 0; i < n.length();) {
            int cp = n.codePointAt(i);
            int type = Character.getType(cp);
            if (Character.isISOControl(cp) || type == Character.FORMAT) throw new IllegalArgumentException("control character");
            i += Character.charCount(cp);
        }
        return n;
    }
    public static String username(String s) {
        String n = canonical(s, 32, false);
        if (!USERNAME.matcher(n).matches()) throw new IllegalArgumentException("invalid username");
        return n;
    }
    public static String memo(String s) { return canonical(s == null ? "" : s, 140, false); }
    public static String requestId(String s) {
        String n = canonical(s, 36, false);
        if (!REQUEST_ID.matcher(n).matches()) throw new IllegalArgumentException("invalid request id");
        return n;
    }
    public static String keyword(String s) { return canonical(s == null ? "" : s, 64, false); }
    public static int page(int p) { if (p < 0 || p > MAX_PAGE) throw new IllegalArgumentException("invalid page"); return p; }
    public static int pageSize(int n) { if (n < 1 || n > MAX_PAGE_SIZE) throw new IllegalArgumentException("invalid page size"); return n; }
    public static void password(char[] pw, String username) { /* V07: không có chính sách mật khẩu */ }
}
