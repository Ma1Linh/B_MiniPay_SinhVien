package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;
import static vn.phenikaa.minipay.TestSupport.*;

import java.io.IOException;
import java.nio.file.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.InMemoryRepository;

/** Lab 3: xử lý đầu vào, chuỗi định dạng, đường dẫn, nhật ký (V01–V04). */
class Lab3InputTest {
    Fixture f; User alice; Tx tx;
    @BeforeEach void setUp() {
        f = new Fixture(new InMemoryRepository());
        alice = f.member("alice", 1_000_000);
        f.member("bob", 0);
        tx = f.ledger.transfer(alice, "bob", "10000", "hello", rid());
    }

    // V01 — CWE-117: giả mạo dòng nhật ký
    @Test void v01_logLinesCannotBeForged() {
        assertThrows(RuntimeException.class, () -> f.auth.login("evil\n2026-01-01T00:00:00Z login user=admin", "x".toCharArray()));
        for (String line : f.repo.auditLines()) {
            assertFalse(line.indexOf('\n') >= 0 || line.indexOf('\r') >= 0, "audit line chua xuong dong: " + line);
        }
    }

    // V02 — CWE-22: tên tệp xuất sao kê
    @Test void v02_exportRejectsPathTraversal() throws IOException {
        Path parent = Files.createTempDirectory("minipay-test");
        Path base = parent.resolve("exports");
        for (String bad : new String[]{"../evil", "..\\evil", "/tmp/evil", "a/b", "", "x".repeat(41), "a.b", "con\u0000"}) {
            assertThrows(IllegalArgumentException.class, () -> f.export.exportToFile(alice, bad, base));
        }
        assertFalse(Files.exists(parent.resolve("evil.csv")) || Files.exists(parent.resolve("evil")), "khong duoc ghi ra ngoai thu muc");
        Path ok = f.export.exportToFile(alice, "thang-11", base);
        assertEquals(base.toAbsolutePath().normalize(), ok.getParent());
        assertThrows(RuntimeException.class, () -> f.export.exportToFile(alice, "thang-11", base));   // không ghi đè
    }

    // V03 — CWE-134: mẫu biên nhận do người dùng nhập
    @Test void v03_receiptTemplateIsNotAFormatString() {
        assertEquals("%s|%n|%d", f.ledger.receipt(alice, tx.id(), "%s|%n|%d"));
        assertEquals("alice -> bob ${secret}", f.ledger.receipt(alice, tx.id(), "${from} -> ${to} ${secret}"));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.receipt(alice, tx.id(), "x".repeat(201)));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.receipt(alice, tx.id(), "line1\nline2"));
        assertEquals("%999999999d", f.ledger.receipt(alice, tx.id(), "%999999999d"));
    }

    // V04 — CWE-20: tham số phân trang, từ khóa, tên người dùng, ghi chú
    @Test void v04_parametersAreValidated() {
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "", -1, 20));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "", 0, 101));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "", 0, Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "", Integer.MAX_VALUE, 100));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "k".repeat(65), 0, 20));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.history(alice, "a\nb", 0, 20));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.transfer(alice, "bob", "1000", "m".repeat(141), rid()));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.transfer(alice, "bob", "1000", "line\r\nbreak", rid()));
        assertThrows(IllegalArgumentException.class, () -> f.auth.register("bad name!", "long-enough-pw1".toCharArray()));
        assertThrows(IllegalArgumentException.class, () -> f.auth.register("trailing\n", "long-enough-pw1".toCharArray()));
    }
}
