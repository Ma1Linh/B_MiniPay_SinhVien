package vn.phenikaa.minipay;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import vn.phenikaa.minipay.model.User;
import vn.phenikaa.minipay.service.*;
import vn.phenikaa.minipay.store.Repository;

/** Dùng chung cho các test: đồng hồ điều khiển được và bộ dịch vụ đã khởi tạo. */
final class TestSupport {
    private TestSupport() { }

    static { System.setProperty("minipay.pbkdf2.iterations", "2000"); }   // băm nhanh trong test (pom cũng đặt)

    static final class MutableClock extends Clock {
        private final AtomicLong millis = new AtomicLong(1_700_000_000_000L);
        void advance(long ms) { millis.addAndGet(ms); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId z) { return this; }
        @Override public long millis() { return millis.get(); }
        @Override public Instant instant() { return Instant.ofEpochMilli(millis.get()); }
    }

    static final class Fixture {
        final Repository repo;
        final MutableClock clock = new MutableClock();
        final AuthService auth;
        final LedgerService ledger;
        final ExportService export;
        final BackupService backup;
        final User admin;
        long deposited = 0;

        Fixture(Repository repo) {
            this.repo = repo;
            Bootstrap.seed(repo, "adminpassword1");
            auth = new AuthService(repo, clock);
            ledger = new LedgerService(repo, clock);
            export = new ExportService(repo, ledger);
            backup = new BackupService(repo, false);
            admin = auth.login("admin", "adminpassword1".toCharArray());
        }

        User member(String name, long fund) {
            User u = auth.register(name, (name + "-password1").toCharArray());
            if (fund > 0) fund(u, fund);
            return u;
        }

        void fund(User u, long amount) {
            long left = amount;
            while (left > 0) {
                long d = Math.min(left, LedgerService.MAX_DEPOSIT);
                ledger.deposit(u, Long.toString(d), rid());
                left -= d;
            }
            deposited += amount;
        }

        /** Bất biến bảo toàn tiền: tổng số dư + tiền đang giữ chờ duyệt = tổng tiền đã nạp. */
        boolean conserved() { return repo.totalBalance() + ledger.pendingEscrow() == deposited; }
    }

    static String rid() { return UUID.randomUUID().toString(); }
}
