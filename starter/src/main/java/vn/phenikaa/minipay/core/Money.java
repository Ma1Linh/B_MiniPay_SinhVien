package vn.phenikaa.minipay.core;

import java.util.Locale;

/**
 * v0 — CỐ Ý CÓ LỖI, chỉ dùng để học. Không triển khai.
 * V14: nhập số tiền không kiểm tra miền (âm, 0, quá lớn), cộng không kiểm tra tràn số.
 * V15: phí tính bằng double rồi cắt phần thập phân => giao dịch dưới 200 đồng không mất phí.
 */
public final class Money {
    private Money() { }

    public static final long MAX_AMOUNT = 1_000_000_000_000L;
    public static final long MAX_BALANCE = 1_000_000_000_000_000L;
    public static final long FEE_BPS = 50;
    public static final long MIN_FEE = 1;

    public static long parse(String s) {
        return Long.parseLong(s.trim());                    // V14: chấp nhận "-100", "0", "9223372036854775807"
    }

    public static long add(long balance, long delta) {
        return balance + delta;                             // V14: tràn số bị bỏ qua (wrap-around), không kiểm trần số dư
    }

    public static long fee(long amount) {
        return (long) (amount * 0.005);                     // V15: double + cắt cụt: fee(199) = 0, sai số lớn khi amount > 2^53
    }

    public static String format(long v) {
        return String.format(Locale.ROOT, "%,d", v).replace(',', '.') + " VND";
    }
}
