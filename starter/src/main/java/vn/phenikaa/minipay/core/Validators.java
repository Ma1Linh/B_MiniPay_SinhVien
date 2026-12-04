package vn.phenikaa.minipay.core;

/** v0 — V04: KHÔNG chuẩn hóa, không kiểm tra danh sách trắng, không giới hạn độ dài/miền giá trị. */
public final class Validators {
    private Validators() { }

    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_PAGE = 10_000;

    public static String canonical(String s, int maxLen, boolean allowNewlines) { return s; }          // V04
    public static String username(String s) { return s; }                                              // V04
    public static String memo(String s) { return s == null ? "" : s; }                                 // V04
    public static String requestId(String s) { return s; }                                             // V04
    public static String keyword(String s) { return s == null ? "" : s; }                              // V04
    public static int page(int p) { return p; }                                                        // V04
    public static int pageSize(int n) { return n; }                                                    // V04
    public static void password(char[] pw, String username) { /* V07: không có chính sách mật khẩu */ }
}
