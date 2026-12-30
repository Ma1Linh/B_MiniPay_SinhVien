package vn.phenikaa.minipay;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vn.phenikaa.minipay.TestSupport.Fixture;
import static vn.phenikaa.minipay.TestSupport.rid;
import vn.phenikaa.minipay.model.Tx;
import vn.phenikaa.minipay.model.User;
import vn.phenikaa.minipay.store.JdbcRepository;
import vn.phenikaa.minipay.store.SimpleDataSource;

/** Lab 4: SQL injection (V05). Chạy trên H2 trong bộ nhớ nên cần H2 trên classpath (Maven đã có). */
class Lab4InjectionH2Test {
    Fixture f; User alice, bob, carol;

    @BeforeEach void setUp() {
        String url = "jdbc:h2:mem:inj" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";
        f = new Fixture(new JdbcRepository(new SimpleDataSource(url, "sa", "")));
        alice = f.member("alice", 1_000_000);
        bob = f.member("bob", 1_000_000);
        carol = f.member("carol", 0);
        f.ledger.transfer(alice, "carol", "1000", "an-trua 100%", rid());
        f.ledger.transfer(bob, "carol", "1000", "bi-mat-cua-bob", rid());
    }

    @Test void v05_loginLookupIsParameterized() {
        for (String evil : new String[]{"' OR '1'='1", "alice' --", "' OR 1=1 --", "x' UNION SELECT 1,'admin','x','ADMIN' --", "alice\"; DROP TABLE users; --"}) {
            assertTrue(f.repo.findUserByName(evil).isEmpty(), "khong duoc khop: " + evil);
        }
        assertTrue(f.repo.findUserByName("alice").isPresent());
    }

    @Test void v05_historySearchCannotLeakOtherUsersRows() {
        long aliceAcc = f.ledger.accountOf(alice).id();
        for (String evil : new String[]{"x%' OR '1'='1", "' OR 1=1 --", "%' OR from_acc > 0 OR memo LIKE '%", "' UNION SELECT id, id, id, id, id, name, pw, id, name FROM users --"}) {
            List<Tx> rows = f.repo.history(aliceAcc, evil, 0, 50);
            assertTrue(rows.isEmpty(), "khong duoc ro ri du lieu voi tu khoa: " + evil);
        }
        List<Tx> mine = f.repo.history(aliceAcc, "an-trua", 0, 50);
        assertEquals(1, mine.size());
        for (Tx t : f.repo.history(aliceAcc, "", 0, 50)) assertTrue(t.fromAcc() == aliceAcc || t.toAcc() == aliceAcc);
    }

    @Test void v05_likeWildcardsAreLiteral() {
        long aliceAcc = f.ledger.accountOf(alice).id();
        assertEquals(1, f.repo.history(aliceAcc, "%", 0, 50).size(), "% chi khop ky tu % that");
        assertEquals(0, f.repo.history(aliceAcc, "_", 0, 50).size(), "_ khong phai ky tu dai dien");
    }

    @Test void v05_stackedStatementsDoNotRun() {
        long aliceAcc = f.ledger.accountOf(alice).id();
        f.repo.history(aliceAcc, "'; DROP TABLE txs; --", 0, 50);
        assertFalse(f.repo.history(aliceAcc, "", 0, 50).isEmpty(), "bang txs van con");
    }

    // Payload của nhóm: thử stacked query để SỬA dữ liệu (không chỉ xóa bảng)
    @Test void v05_groupPayloadStackedUpdateDoesNotRun() {
        long aliceAcc = f.ledger.accountOf(alice).id();
        long before = f.repo.history(aliceAcc, "an-trua", 0, 50).get(0).amount();
        f.repo.history(aliceAcc, "x'; UPDATE txs SET amount=999999999 WHERE 1=1; --", 0, 50);
        long after = f.repo.history(aliceAcc, "an-trua", 0, 50).get(0).amount();
        assertEquals(before, after, "stacked UPDATE khong duoc thuc thi qua tham so tim kiem");
    }

    // Payload của nhóm: dùng chú thích khối /**/ thay dấu cách, thử né bộ lọc theo từ khóa
    @Test void v05_groupPayloadsAreNeutralized() {
        for (String evil : new String[]{
                "alice'/**/OR/**/'1'='1",
                "alice' OR 'a'='a' LIMIT 1 --",
                "nobody' OR role='ADMIN"
        }) {
            assertTrue(f.repo.findUserByName(evil).isEmpty(), "payload cua nhom khong duoc khop: " + evil);
        }
    }
}
