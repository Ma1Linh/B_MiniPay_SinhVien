package vn.phenikaa.minipay.model;

/** Một giao dịch. amount và fee tính bằng đồng; fromAcc/toAcc là mã tài khoản. */
public record Tx(long id, long fromAcc, long toAcc, long amount, long fee, String memo,
                 TxStatus status, long createdAt, String requestId) {
    public Tx withId(long newId) { return new Tx(newId, fromAcc, toAcc, amount, fee, memo, status, createdAt, requestId); }
    public Tx withStatus(TxStatus s) { return new Tx(id, fromAcc, toAcc, amount, fee, memo, s, createdAt, requestId); }
    /** Tổng tiền bị trừ khỏi người gửi. */
    public long total() { return amount + fee; }
}
