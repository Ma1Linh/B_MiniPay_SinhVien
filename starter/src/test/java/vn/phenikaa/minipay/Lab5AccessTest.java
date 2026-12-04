package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;
import static vn.phenikaa.minipay.TestSupport.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.phenikaa.minipay.core.PasswordHasher;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.service.ServiceException;
import vn.phenikaa.minipay.store.InMemoryRepository;

/** Lab 5: xác thực, phân quyền, IDOR (V07, V08, V10 phần mặc định, V11). */
class Lab5AccessTest {
    Fixture f; User alice, bob, carol; Tx tx;
    @BeforeEach void setUp() {
        f = new Fixture(new InMemoryRepository());
        alice = f.member("alice", 1_000_000);
        bob = f.member("bob", 0);
        carol = f.member("carol", 0);
        tx = f.ledger.transfer(alice, "bob", "10000", "hello", rid());
    }

    // V07 — CWE-916/328
    @Test void v07_passwordsAreSaltedSlowHashes() {
        String h1 = PasswordHasher.hash("correct horse battery".toCharArray());
        String h2 = PasswordHasher.hash("correct horse battery".toCharArray());
        assertTrue(h1.startsWith("pbkdf2$"), "dinh dang pbkdf2$iter$salt$hash");
        assertFalse(h1.equals(h2), "hai lan bam phai khac nhau (muoi ngau nhien)");
        assertTrue(PasswordHasher.verify("correct horse battery".toCharArray(), h1));
        assertFalse(PasswordHasher.verify("correct horse batterz".toCharArray(), h1));
        assertFalse(PasswordHasher.verify("x".toCharArray(), "garbage"));
        assertFalse(f.repo.findUserByName("alice").orElseThrow().pwHash().matches("[0-9a-f]{32,64}"), "khong luu bam khong muoi");
    }

    @Test void v07_passwordPolicyAndLockout() {
        assertThrows(IllegalArgumentException.class, () -> f.auth.register("dave", "short".toCharArray()));
        for (int i = 0; i < 5; i++) assertThrows(ServiceException.class, () -> f.auth.login("alice", "wrong-password-x".toCharArray()));
        assertThrows(ServiceException.Locked.class, () -> f.auth.login("alice", "alice-password1".toCharArray()));   // đúng mật khẩu vẫn bị khóa
        f.clock.advance(5 * 60_000L + 1);
        assertNotNull(f.auth.login("alice", "alice-password1".toCharArray()));
    }

    @Test void v07_loginErrorsDoNotRevealWhichPartWasWrong() {
        String a = assertThrows(ServiceException.class, () -> f.auth.login("alice", "wrong-password-x".toCharArray())).getMessage();
        String b = assertThrows(ServiceException.class, () -> f.auth.login("nobody", "wrong-password-x".toCharArray())).getMessage();
        assertEquals(a, b);
    }

    // V08 — CWE-639: IDOR
    @Test void v08_onlyPartiesCanViewTransaction() {
        assertEquals(tx.id(), f.ledger.getTx(alice, tx.id()).id());
        assertEquals(tx.id(), f.ledger.getTx(bob, tx.id()).id());
        assertThrows(ServiceException.NotFound.class, () -> f.ledger.getTx(carol, tx.id()));
        assertThrows(ServiceException.NotFound.class, () -> f.ledger.receipt(carol, tx.id(), null));
        assertThrows(ServiceException.NotFound.class, () -> f.ledger.getTx(f.admin, tx.id()));   // quản trị chỉ xem giao dịch đang chờ duyệt
    }

    // V11 — CWE-862: phân quyền theo vai trò ở lớp dịch vụ
    @Test void v11_roleChecksAreEnforcedInServices() {
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.pending(alice));
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.audit(alice));
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.users(alice));
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.approve(alice, tx.id()));
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.reject(alice, tx.id()));
        assertThrows(ServiceException.Forbidden.class, () -> f.backup.export(alice));
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.transfer(f.admin, "bob", "1000", "", rid()));
        assertThrows(ServiceException.Forbidden.class, () -> f.ledger.deposit(f.admin, "1000", rid()));
    }

    @Test void v11_systemAccountCannotLogInAndAdminHasNoDefaultPassword() {
        assertThrows(ServiceException.class, () -> f.auth.login("club", "!".toCharArray()));
        vn.phenikaa.minipay.store.Repository fresh = new InMemoryRepository();
        java.util.Optional<String> generated = vn.phenikaa.minipay.service.Bootstrap.seed(fresh, null);
        vn.phenikaa.minipay.service.AuthService a2 = new vn.phenikaa.minipay.service.AuthService(fresh, f.clock);
        assertThrows(ServiceException.class, () -> a2.login("admin", "admin123".toCharArray()), "khong co mat khau mac dinh co dinh");
        assertTrue(generated.isPresent(), "mat khau admin phai duoc sinh ngau nhien khi khong cau hinh");
        assertThrows(IllegalArgumentException.class, () -> f.auth.register("admin", "another-password1".toCharArray()));
    }
}
