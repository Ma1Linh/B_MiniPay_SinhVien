package vn.phenikaa.minipay.core;

/** v1 — V01 (CWE-117): mọi dữ liệu ghi vào log đều qua sanitize; tên sự kiện cố định + cặp khóa=giá trị. */
public final class SafeLog {
    private SafeLog() { }
    private static final System.Logger LOG = System.getLogger("minipay");
    private static final int MAX = 200;

    public static String sanitize(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length();) {
            int c = s.codePointAt(i);
            i += Character.charCount(c);
            if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else if (Character.isISOControl(c) || Character.getType(c) == Character.FORMAT)
                b.append(String.format("\\u%04x", c));
            else if (b.length() + Character.charCount(c) <= MAX) b.appendCodePoint(c); else break;
            if (b.length() >= MAX) { b.setLength(MAX); break; }
        }
        return b.toString();
    }

    public static String event(String name, Object... kv) {
        StringBuilder b = new StringBuilder(sanitize(name));
        for (int i = 0; i + 1 < kv.length; i += 2)
            b.append(' ').append(sanitize(String.valueOf(kv[i])))
             .append('=').append(sanitize(String.valueOf(kv[i + 1])));
        return b.toString();
    }

    public static void info(String line) { LOG.log(System.Logger.Level.INFO, sanitize(line)); }
}