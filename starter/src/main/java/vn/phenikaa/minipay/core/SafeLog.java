package vn.phenikaa.minipay.core;

/** Log values are escaped and bounded so untrusted text stays on one record. */
public final class SafeLog {
    private SafeLog() { }
    private static final System.Logger LOG = System.getLogger("minipay");

    public static String sanitize(String s) {
        if (s == null) return "null";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length() && out.length() < 200;) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            int type = Character.getType(cp);
            if (Character.isISOControl(cp) || type == Character.FORMAT) {
                out.append(String.format("\\u%04X", cp));
            } else out.appendCodePoint(cp);
        }
        if (out.length() > 200) return out.substring(0, 200);
        if (s.length() > 200) out.append("...");
        return out.toString();
    }

    public static String event(String name, Object... kv) {
        StringBuilder b = new StringBuilder(sanitize(name));
        for (int i = 0; i + 1 < kv.length; i += 2) b.append(' ').append(sanitize(String.valueOf(kv[i]))).append('=').append(sanitize(String.valueOf(kv[i + 1])));
        return b.toString();
    }

    public static void info(String line) { LOG.log(System.Logger.Level.INFO, line); }
}
