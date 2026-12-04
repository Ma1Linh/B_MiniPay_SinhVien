package vn.phenikaa.minipay.core;

/** v0 — V17 (CWE-1236): không vô hiệu hóa công thức bảng tính (=, +, -, @). */
public final class Csv {
    private Csv() { }

    public static String cell(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;                                           // V17
    }
}
