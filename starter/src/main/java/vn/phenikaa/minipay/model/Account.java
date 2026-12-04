package vn.phenikaa.minipay.model;

/** Số dư tính bằng đồng (VND), số nguyên không âm. */
public record Account(long id, long userId, long balance) {
    public Account withBalance(long b) { return new Account(id, userId, b); }
}
