package vn.phenikaa.minipay.store;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import vn.phenikaa.minipay.model.*;

/**
 * Kho dữ liệu trong bộ nhớ. Cấu trúc dữ liệu an toàn luồng; "giao dịch" là một khóa toàn cục
 * (đủ cho kiểm thử và CLI). Không có rollback: dịch vụ phải kiểm tra hết trước khi ghi.
 */
public class InMemoryRepository implements Repository {
    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final Map<Long, Account> accounts = new ConcurrentHashMap<>();
    private final Map<Long, Tx> txs = new ConcurrentHashMap<>();
    private final List<String> audit = new CopyOnWriteArrayList<>();
    private final AtomicLong userSeq = new AtomicLong(), accSeq = new AtomicLong(), txSeq = new AtomicLong();
    private final ReentrantLock txLock = new ReentrantLock();

    @Override public synchronized User createUser(String name, String pwHash, Role role) {
        if (findUserByName(name).isPresent()) throw new DuplicateUserException(name);
        User u = new User(userSeq.incrementAndGet(), name, pwHash, role);
        users.put(u.id(), u);
        return u;
    }
    @Override public Optional<User> findUserByName(String name) {
        return users.values().stream().filter(u -> u.name().equals(name)).findFirst();
    }
    @Override public Optional<User> findUser(long id) { return Optional.ofNullable(users.get(id)); }
    @Override public List<User> listUsers() {
        return users.values().stream().sorted(Comparator.comparingLong(User::id)).collect(Collectors.toList());
    }

    @Override public Account createAccount(long userId) {
        Account a = new Account(accSeq.incrementAndGet(), userId, 0);
        accounts.put(a.id(), a);
        return a;
    }
    @Override public Optional<Account> findAccountByUser(long userId) {
        return accounts.values().stream().filter(a -> a.userId() == userId).findFirst();
    }
    @Override public Optional<Account> findAccount(long id) { return Optional.ofNullable(accounts.get(id)); }
    @Override public List<Account> lockAccounts(long... ids) {
        if (!txLock.isHeldByCurrentThread()) throw new IllegalStateException("lockAccounts outside transaction");
        return Arrays.stream(ids).distinct().sorted()
                .mapToObj(id -> accounts.get(id)).filter(Objects::nonNull).collect(Collectors.toList());
    }
    @Override public void setBalance(long accountId, long newBalance) {
        accounts.computeIfPresent(accountId, (k, a) -> a.withBalance(newBalance));
    }

    @Override public synchronized Tx insertTx(Tx tx) {
        if (tx.requestId() != null && findTxByRequest(tx.fromAcc(), tx.requestId()).isPresent())
            throw new DuplicateRequestException(tx.requestId());
        Tx t = tx.withId(txSeq.incrementAndGet());
        txs.put(t.id(), t);
        return t;
    }
    @Override public Optional<Tx> findTx(long id) { return Optional.ofNullable(txs.get(id)); }
    @Override public Optional<Tx> findTxByRequest(long fromAcc, String requestId) {
        if (requestId == null) return Optional.empty();
        return txs.values().stream().filter(t -> t.fromAcc() == fromAcc && requestId.equals(t.requestId())).findFirst();
    }
    @Override public synchronized boolean transitionTx(long id, TxStatus from, TxStatus to) {
        Tx t = txs.get(id);
        if (t == null || t.status() != from) return false;
        txs.put(id, t.withStatus(to));
        return true;
    }
    @Override public List<Tx> history(long accountId, String keyword, int page, int size) {
        String kw = keyword == null ? "" : keyword.toLowerCase(Locale.ROOT);
        return txs.values().stream()
                .filter(t -> t.fromAcc() == accountId || t.toAcc() == accountId)
                .filter(t -> kw.isEmpty() || (t.memo() != null && t.memo().toLowerCase(Locale.ROOT).contains(kw)))
                .sorted(Comparator.comparingLong(Tx::id).reversed())
                .skip((long) page * size).limit(size).collect(Collectors.toList());
    }
    @Override public List<Tx> pending() {
        return txs.values().stream().filter(t -> t.status() == TxStatus.PENDING)
                .sorted(Comparator.comparingLong(Tx::id)).collect(Collectors.toList());
    }

    @Override public void audit(String line) { audit.add(line); }
    @Override public List<String> auditLines() { return List.copyOf(audit); }
    @Override public long totalBalance() { return accounts.values().stream().mapToLong(Account::balance).sum(); }

    @Override public <T> T inTransaction(Supplier<T> work) {
        txLock.lock();
        try { return work.get(); } finally { txLock.unlock(); }
    }
}
