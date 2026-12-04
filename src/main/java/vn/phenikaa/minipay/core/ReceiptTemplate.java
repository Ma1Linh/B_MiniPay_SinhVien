package vn.phenikaa.minipay.core;

import java.util.Map;

/** v0 — V03 (CWE-134): mẫu do người dùng nhập được dùng trực tiếp làm chuỗi định dạng của String.format. */
public final class ReceiptTemplate {
    private ReceiptTemplate() { }
    public static final String DEFAULT = "Giao dich %s: %s -> %s, so tien %s";   // thứ tự đối số: id, from, to, amount

    public static String render(String template, Map<String, String> values) {
        return String.format(template, values.get("id"), values.get("from"), values.get("to"), values.get("amount"));   // V03
    }
}
