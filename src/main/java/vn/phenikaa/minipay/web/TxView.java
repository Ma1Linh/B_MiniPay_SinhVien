package vn.phenikaa.minipay.web;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import vn.phenikaa.minipay.core.Money;
import vn.phenikaa.minipay.model.Tx;
import vn.phenikaa.minipay.service.LedgerService;

/** Dữ liệu hiển thị của một giao dịch (đã định dạng sẵn; mẫu Thymeleaf chỉ dùng th:text để mã hóa đầu ra). */
public record TxView(long id, String from, String to, String amount, String fee, String status, String memo, String time) {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    public static TxView of(Tx t, LedgerService ledger) {
        return new TxView(t.id(), ledger.nameOf(t.fromAcc()), ledger.nameOf(t.toAcc()), Money.format(t.amount()),
                Money.format(t.fee()), t.status().name(), t.memo(), FMT.format(Instant.ofEpochMilli(t.createdAt())));
    }
}
