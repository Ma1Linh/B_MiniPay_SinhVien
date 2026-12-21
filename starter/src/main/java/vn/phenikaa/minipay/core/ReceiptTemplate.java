package vn.phenikaa.minipay.core;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** v1 — V03 (CWE-134): mẫu người dùng chỉ được thay các chỗ trống cố định, không đi qua String.format. */
public final class ReceiptTemplate {
    private ReceiptTemplate() { }
    public static final String DEFAULT = "Giao dich ${id}: ${from} -> ${to}, so tien ${amount}";

    private static final Pattern SLOT = Pattern.compile("\\$\\{(from|to|amount|id)}");

    public static String render(String template, Map<String, String> values) {
        String t = Validators.canonical(template, 200, false);
        Matcher m = SLOT.matcher(t);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String v = values.get(m.group(1));
            m.appendReplacement(sb, Matcher.quoteReplacement(v == null ? "" : v));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}