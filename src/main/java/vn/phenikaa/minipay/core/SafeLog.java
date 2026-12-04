package vn.phenikaa.minipay.core;

/** v0 — V01 (CWE-117): ghi nhật ký nguyên văn dữ liệu người dùng, ký tự xuống dòng giả mạo được dòng log. */
public final class SafeLog {
    private SafeLog() { }
    private static final System.Logger LOG = System.getLogger("minipay");

    public static String sanitize(String s) { return String.valueOf(s); }   // V01: không làm sạch

    public static String event(String name, Object... kv) {
        StringBuilder b = new StringBuilder(name);
        for (int i = 0; i + 1 < kv.length; i += 2) b.append(' ').append(kv[i]).append('=').append(kv[i + 1]);   // V01
        return b.toString();
    }

    public static void info(String line) { LOG.log(System.Logger.Level.INFO, line); }
}
