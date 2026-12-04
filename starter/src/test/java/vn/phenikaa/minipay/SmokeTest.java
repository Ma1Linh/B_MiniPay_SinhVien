package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;
import static vn.phenikaa.minipay.TestSupport.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.InMemoryRepository;

/** Lab 1: bài kiểm thử khói đầu tiên (baseline v0). Phải xanh ngay trên v0 và phải còn xanh sau mọi lab. */
class SmokeTest {
    Fixture f;
    @BeforeEach void setUp() { f = new Fixture(new InMemoryRepository()); }

    @Test void registerLoginDepositTransfer() {
        User alice = f.member("alice", 0), bob = f.member("bob", 0);
        f.fund(alice, 1_000_000);
        Tx t = f.ledger.transfer(alice, "bob", "100000", "tien an trua", rid());
        assertEquals(TxStatus.COMPLETED, t.status());
        assertEquals(1_000_000 - 100_000 - t.fee(), f.ledger.balance(alice));
        assertEquals(100_000, f.ledger.balance(bob));
        assertTrue(f.conserved(), "tien phai duoc bao toan");
    }

    @Test void loginWorksAndWrongPasswordFails() {
        f.member("carol", 0);
        assertNotNull(f.auth.login("carol", "carol-password1".toCharArray()));
        assertThrows(RuntimeException.class, () -> f.auth.login("carol", "wrong-password".toCharArray()));
    }

    @Test void largeTransferWaitsForApproval() {
        User alice = f.member("alice", 20_000_000), bob = f.member("bob", 0);
        Tx t = f.ledger.transfer(alice, "bob", "6000000", "hoc phi", rid());
        assertEquals(TxStatus.PENDING, t.status());
        assertEquals(0, f.ledger.balance(bob));
        f.ledger.approve(f.admin, t.id());
        assertEquals(6_000_000, f.ledger.balance(bob));
        assertTrue(f.conserved());
    }
}
