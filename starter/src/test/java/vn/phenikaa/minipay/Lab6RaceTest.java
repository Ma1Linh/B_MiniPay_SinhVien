package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;
import static vn.phenikaa.minipay.TestSupport.*;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.service.ServiceException;
import vn.phenikaa.minipay.store.*;

/** Lab 6: điều kiện tranh chấp và toàn vẹn số tiền (V12, V13). Lớp con Lab6RaceH2Test chạy lại trên H2. */
class Lab6RaceTest {
    Fixture f; User alice, bob;

    protected Repository newRepository() { return new InMemoryRepository(); }

    @BeforeEach void setUp() {
        f = new Fixture(newRepository());
        alice = f.member("alice", 100_000);
        bob = f.member("bob", 0);
    }

    private <T> List<Object> runConcurrently(int n, Callable<T> job) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n), go = new CountDownLatch(1);
        List<Future<Object>> fs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            fs.add(pool.submit(() -> {
                ready.countDown(); go.await();
                try { return job.call(); } catch (Exception e) { return e; }
            }));
        }
        ready.await(); go.countDown();
        List<Object> out = new ArrayList<>();
        for (Future<Object> x : fs) out.add(x.get(30, TimeUnit.SECONDS));
        pool.shutdown();
        return out;
    }

    // V12 — CWE-362/367: kiểm tra số dư rồi mới trừ (chi tiêu kép)
    @Test void v12_concurrentTransfersCannotOverdraw() throws Exception {
        // mỗi lệnh 10.000 + phí 50 = 10.050; số dư 100.000 chỉ đủ cho đúng 9 lệnh
        List<Object> r = runConcurrently(20, () -> f.ledger.transfer(alice, "bob", "10000", "race", rid()));
        long ok = r.stream().filter(x -> x instanceof Tx).count();
        assertEquals(9, ok, "chi 9 lenh duoc thanh cong");
        assertTrue(f.ledger.balance(alice) >= 0, "so du khong duoc am");
        assertEquals(100_000 - 9 * 10_050, f.ledger.balance(alice));
        assertEquals(9 * 10_000, f.ledger.balance(bob));
        assertTrue(f.conserved(), "tien phai duoc bao toan");
    }

    // V13a — gửi lặp cùng một yêu cầu (bấm hai lần, phát lại) chỉ tạo một giao dịch
    @Test void v13_duplicateRequestIsIdempotent() throws Exception {
        String rid = rid();
        Tx first = f.ledger.transfer(alice, "bob", "10000", "once", rid);
        Tx again = f.ledger.transfer(alice, "bob", "10000", "once", rid);
        assertEquals(first.id(), again.id());
        assertEquals(100_000 - 10_050, f.ledger.balance(alice));

        String rid2 = rid();
        List<Object> r = runConcurrently(8, () -> f.ledger.transfer(alice, "bob", "1000", "same", rid2));
        Set<Long> ids = new HashSet<>();
        for (Object x : r) if (x instanceof Tx t) ids.add(t.id());
        assertEquals(1, ids.size(), "cung requestId chi duoc ra mot giao dich");
        assertEquals(100_000 - 10_050 - 1_005, f.ledger.balance(alice));
        assertTrue(f.conserved());
    }

    @Test void v13_depositIsIdempotentToo() throws Exception {
        String rid = rid();
        f.ledger.deposit(alice, "5000", rid);
        f.ledger.deposit(alice, "5000", rid);
        f.deposited += 5_000;
        assertEquals(105_000, f.ledger.balance(alice));
        assertTrue(f.conserved());
    }

    // V13b — một giao dịch chờ duyệt chỉ được xử lý đúng một lần
    @Test void v13_pendingTransactionIsDecidedOnce() throws Exception {
        f.fund(alice, 20_000_000);
        Tx t = f.ledger.transfer(alice, "bob", "6000000", "hoc phi", rid());
        assertEquals(TxStatus.PENDING, t.status());
        User admin2 = f.repo.createUser("admin2", "!", Role.ADMIN);
        AtomicInteger i = new AtomicInteger();
        List<Object> r = runConcurrently(6, () -> i.incrementAndGet() % 2 == 0 ? f.ledger.approve(f.admin, t.id()) : f.ledger.approve(admin2, t.id()));
        long ok = r.stream().filter(x -> x instanceof Tx).count();
        assertEquals(1, ok, "chi mot lan duyet thanh cong");
        long conflicts = r.stream().filter(x -> x instanceof ServiceException.Conflict).count();
        assertEquals(5, conflicts);
        assertEquals(6_000_000, f.ledger.balance(bob));
        assertTrue(f.conserved());
        assertThrows(ServiceException.Conflict.class, () -> f.ledger.reject(f.admin, t.id()));   // đã duyệt rồi thì không từ chối được nữa
    }

    @Test void rejectRefundsSenderInFull() {
        f.fund(alice, 20_000_000);
        long before = f.ledger.balance(alice);
        Tx t = f.ledger.transfer(alice, "bob", "6000000", "x", rid());
        assertEquals(before - 6_030_000, f.ledger.balance(alice));
        f.ledger.reject(f.admin, t.id());
        assertEquals(before, f.ledger.balance(alice));
        assertEquals(0, f.ledger.balance(bob));
        assertTrue(f.conserved());
    }

    // Tránh deadlock khi hai bên chuyển cho nhau cùng lúc
    @Test void crossTransfersDoNotDeadlock() throws Exception {
        f.fund(bob, 100_000);
        AtomicInteger i = new AtomicInteger();
        List<Object> r = runConcurrently(16, () -> i.incrementAndGet() % 2 == 0
                ? f.ledger.transfer(alice, "bob", "1000", "ab", rid())
                : f.ledger.transfer(bob, "alice", "1000", "ba", rid()));
        for (Object x : r) assertTrue(x instanceof Tx, "khong lenh nao bi loi: " + x);
        assertTrue(f.conserved());
    }
}
