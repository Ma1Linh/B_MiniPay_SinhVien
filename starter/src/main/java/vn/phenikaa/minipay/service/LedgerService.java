package vn.phenikaa.minipay.service;

import java.time.Clock;
import java.util.*;
import vn.phenikaa.minipay.core.*;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.Repository;

/**
 * v0 — CỐ Ý CÓ LỖI.
 * V08 getTx không kiểm tra chủ sở hữu; V11 không kiểm tra vai trò; V12 kiểm tra số dư rồi mới trừ (không khóa, không giao dịch);
 * V13 không idempotent, duyệt hai lần được; V14 tin số tiền người dùng nhập.
 */
public class LedgerService {
    public static final long APPROVAL_THRESHOLD = 5_000_000L;
    public static final long MAX_DEPOSIT = 20_000_000L;

    private final Repository repo;
    private final Clock clock;

    public LedgerService(Repository repo, Clock clock) { this.repo = repo; this.clock = clock; }

    /** Giả lập độ trễ gọi cổng thanh toán/ngân hàng: cửa sổ tranh chấp thực tế giữa "kiểm tra" và "ghi". */
    private static void simulateLatency() {
        try { Thread.sleep(3); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    public Account accountOf(User u) {
        return repo.findAccountByUser(u.id()).orElseThrow(() -> new ServiceException.NotFound("account"));
    }
    private Account club() {
        return accountOf(repo.findUserByName(Bootstrap.CLUB).orElseThrow(() -> new IllegalStateException("club missing")));
    }

    public long balance(User actor) { return accountOf(actor).balance(); }          // V11: không kiểm tra vai trò

    public Tx deposit(User actor, String amountStr, String requestId) {
        Validators.requestId(requestId);
        long amount = Money.parse(amountStr);                                       // V14: không giới hạn, không idempotent (V13)
        Account a = accountOf(actor);
        Tx t = repo.insertTx(new Tx(0, 0, a.id(), amount, 0, "Nap tien", TxStatus.COMPLETED, clock.millis(), null));
        repo.setBalance(a.id(), Money.add(a.balance(), amount));                    // V14: tràn số
        repo.audit(clock.instant() + " " + SafeLog.event("deposit", "user", actor.name(), "amount", amount, "tx", t.id()));
        return t;
    }

    public Tx transfer(User actor, String toName, String amountStr, String memo, String requestId) {
        toName = Validators.username(toName);
        memo = Validators.memo(memo);
        Validators.requestId(requestId);
        long amount = Money.parse(amountStr);                                       // V14: số âm = ăn cắp tiền
        long fee = Money.fee(amount);                                               // V15
        long total = amount + fee;
        User recipient = repo.findUserByName(toName).orElseThrow(() -> new ServiceException.NotFound("recipient"));
        Account from = accountOf(actor), to = accountOf(recipient), club = club();

        Account f = repo.findAccount(from.id()).orElseThrow();
        if (f.balance() < total) throw new ServiceException.Insufficient();         // V12: kiểm tra ...
        simulateLatency();
        boolean needsApproval = amount >= APPROVAL_THRESHOLD;
        Tx saved = repo.insertTx(new Tx(0, from.id(), to.id(), amount, fee, memo,
                needsApproval ? TxStatus.PENDING : TxStatus.COMPLETED, clock.millis(), null));   // V13: bỏ requestId
        repo.setBalance(from.id(), f.balance() - total);                            // V12: ... rồi mới ghi, từ giá trị cũ (mất cập nhật)
        if (!needsApproval) {
            repo.setBalance(to.id(), to.balance() + amount);                        // V12: dùng số dư đã đọc từ trước
            repo.setBalance(club.id(), club.balance() + fee);
        }
        repo.audit(clock.instant() + " " + SafeLog.event("transfer", "from", actor.name(), "to", toName,
                "amount", amount, "status", saved.status(), "tx", saved.id()));
        return saved;
    }

    public List<Tx> history(User actor, String keyword, int page, int size) {
        return repo.history(accountOf(actor).id(), Validators.keyword(keyword), Validators.page(page), Validators.pageSize(size));
    }

    public Tx getTx(User actor, long id) {
        return repo.findTx(id).orElseThrow(() -> new ServiceException.NotFound("tx"));   // V08: IDOR — ai cũng xem được
    }

    public String receipt(User actor, long txId, String template) {
        Tx t = getTx(actor, txId);
        String tpl = (template == null || template.isBlank()) ? ReceiptTemplate.DEFAULT : template;
        Map<String, String> v = new HashMap<>();
        v.put("id", Long.toString(t.id()));
        v.put("from", nameOf(t.fromAcc()));
        v.put("to", nameOf(t.toAcc()));
        v.put("amount", Money.format(t.amount()));
        return ReceiptTemplate.render(tpl, v);
    }

    public String nameOf(long accountId) {
        if (accountId == 0) return "external";
        return repo.findAccount(accountId).flatMap(a -> repo.findUser(a.userId())).map(User::name).orElse("?");
    }

    // V11: các thao tác quản trị không kiểm tra vai trò ở lớp dịch vụ
    public List<Tx> pending(User actor) { return repo.pending(); }
    public List<String> audit(User actor) { return repo.auditLines(); }
    public List<User> users(User actor) { return repo.listUsers(); }

    public Tx approve(User admin, long txId) {
        Tx t = repo.findTx(txId).orElseThrow(() -> new ServiceException.NotFound("tx"));
        if (t.status() != TxStatus.PENDING) throw new ServiceException.Conflict("already processed");   // V13: kiểm tra ...
        simulateLatency();
        Account to = repo.findAccount(t.toAcc()).orElseThrow(), club = club();
        repo.setBalance(t.toAcc(), to.balance() + t.amount());                      // ... rồi mới ghi: hai quản trị cùng duyệt => cộng hai lần
        repo.setBalance(club.id(), club.balance() + t.fee());
        repo.transitionTx(txId, TxStatus.PENDING, TxStatus.COMPLETED);              // V13: bỏ qua kết quả trả về
        repo.audit(clock.instant() + " " + SafeLog.event("approve", "admin", admin.name(), "tx", txId));
        return t.withStatus(TxStatus.COMPLETED);
    }

    public Tx reject(User admin, long txId) {
        Tx t = repo.findTx(txId).orElseThrow(() -> new ServiceException.NotFound("tx"));
        if (t.status() != TxStatus.PENDING) throw new ServiceException.Conflict("already processed");
        simulateLatency();
        Account from = repo.findAccount(t.fromAcc()).orElseThrow();
        repo.setBalance(from.id(), from.balance() + t.total());
        repo.transitionTx(txId, TxStatus.PENDING, TxStatus.REJECTED);
        repo.audit(clock.instant() + " " + SafeLog.event("reject", "admin", admin.name(), "tx", txId));
        return t.withStatus(TxStatus.REJECTED);
    }

    public long pendingEscrow() { return repo.pending().stream().mapToLong(Tx::total).sum(); }
}
