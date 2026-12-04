package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;
import static vn.phenikaa.minipay.TestSupport.*;

import java.io.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.phenikaa.minipay.core.Money;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.service.*;
import vn.phenikaa.minipay.store.InMemoryRepository;

/** Lab 7: miền giá trị, làm tròn tiền, giải tuần tự hóa, CSV (V14–V17). */
class Lab7MoneyAndDataTest {
    Fixture f; User alice, bob;
    @BeforeEach void setUp() {
        f = new Fixture(new InMemoryRepository());
        alice = f.member("alice", 1_000_000);
        bob = f.member("bob", 500_000);
        EvilPayload.triggered = false;
    }

    // V14 — CWE-20/190/1284
    @Test void v14_amountsAreValidatedStrictly() {
        for (String bad : new String[]{"-100", "0", "NaN", "Infinity", "1e5", "1.5", "1 000", "", " ", "0x10", "+5",
                "9223372036854775807", "9223372036854775808", "1000000000001", "٣٤"}) {
            assertThrows(IllegalArgumentException.class, () -> Money.parse(bad), "phai tu choi: '" + bad + "'");
        }
        assertEquals(1000, Money.parse("1000"));
        assertEquals(1000, Money.parse(" 1000 "));
        assertEquals(Money.MAX_AMOUNT, Money.parse("1000000000000"));
    }

    @Test void v14_negativeAmountCannotStealMoney() {
        long a0 = f.ledger.balance(alice), b0 = f.ledger.balance(bob);
        assertThrows(IllegalArgumentException.class, () -> f.ledger.transfer(alice, "bob", "-5000", "x", rid()));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.transfer(alice, "bob", "0", "x", rid()));
        assertEquals(a0, f.ledger.balance(alice));
        assertEquals(b0, f.ledger.balance(bob));
    }

    @Test void v14_depositLimitsAndOverflow() {
        assertThrows(IllegalArgumentException.class, () -> f.ledger.deposit(alice, "9223372036854775807", rid()));
        assertThrows(IllegalArgumentException.class, () -> f.ledger.deposit(alice, Long.toString(LedgerService.MAX_DEPOSIT + 1), rid()));
        assertThrows(ArithmeticException.class, () -> Money.add(Long.MAX_VALUE, 1));
        assertThrows(IllegalArgumentException.class, () -> Money.add(Money.MAX_BALANCE, 1));
        assertTrue(f.conserved());
    }

    // V15 — CWE-1339/682: làm tròn phí
    @Test void v15_feeRoundsUpAndNeverZero() {
        assertEquals(1, Money.fee(1));
        assertEquals(1, Money.fee(199));
        assertEquals(1, Money.fee(200));
        assertEquals(2, Money.fee(201));
        assertEquals(500, Money.fee(100_000));
        assertEquals(25_000, Money.fee(5_000_000));
        assertEquals(5_000_000_000L, Money.fee(Money.MAX_AMOUNT));
    }

    @Test void v15_microTransfersStillPayFee() {
        long club0 = f.repo.findAccountByUser(f.repo.findUserByName("club").orElseThrow().id()).orElseThrow().balance();
        for (int i = 0; i < 10; i++) f.ledger.transfer(alice, "bob", "199", "salami", rid());
        long club1 = f.repo.findAccountByUser(f.repo.findUserByName("club").orElseThrow().id()).orElseThrow().balance();
        assertEquals(10, club1 - club0, "moi lenh nho van phai nop phi toi thieu 1 dong");
        assertTrue(f.conserved());
    }

    // V16 — CWE-502
    private static byte[] serialize(Object o) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(b)) { out.writeObject(o); }
        return b.toByteArray();
    }

    @Test void v16_legacyDeserializationRejectsUnexpectedClasses() throws Exception {
        byte[] evil = serialize(new java.util.ArrayList<Object>(List.of(new EvilPayload())));
        BackupService legacy = new BackupService(f.repo, true);
        assertThrows(IOException.class, () -> legacy.importLegacy(f.admin, evil));
        assertFalse(EvilPayload.triggered, "payload khong duoc phep chay trong luc giai tuan tu hoa");
        byte[] direct = serialize(new EvilPayload());
        assertThrows(IOException.class, () -> legacy.importLegacy(f.admin, direct));
        assertFalse(EvilPayload.triggered);
    }

    @Test void v16_legacyFormatIsDisabledByDefault() throws Exception {
        byte[] data = serialize(new java.util.ArrayList<Object>());
        assertThrows(ServiceException.Forbidden.class, () -> f.backup.importLegacy(f.admin, data));
        assertThrows(IllegalArgumentException.class, () -> f.backup.importArchive(f.admin, data));   // không phải MPBK1
        assertFalse(EvilPayload.triggered);
    }

    @Test void v16_plainTextBackupRoundTrip() throws Exception {
        f.ledger.transfer(alice, "bob", "10000", "ghi chu co dau: xin chao", rid());
        byte[] bk = f.backup.export(f.admin);
        assertTrue(new String(bk, java.nio.charset.StandardCharsets.UTF_8).startsWith("MPBK1\n"));
        List<BackupService.ArchiveRow> rows = f.backup.importArchive(f.admin, bk);
        assertTrue(rows.size() >= 3);
        assertTrue(rows.stream().anyMatch(r -> "ghi chu co dau: xin chao".equals(r.memo())));
        BackupService legacy = new BackupService(f.repo, true);
        assertEquals(rows.size(), legacy.importLegacy(f.admin, legacy.exportLegacy(f.admin)).size());   // định dạng cũ hợp lệ vẫn đọc được qua bộ lọc
    }

    @Test void v16_malformedBackupsAreRejected() {
        for (String bad : new String[]{"", "MPBK1\n", "MPBK1\n-1\n", "MPBK1\n99999999\n", "MPBK1\n1\n1\t2\t3\n", "NOPE\n0\n",
                "MPBK1\n1\n1\t0\t2\t-5\t0\tCOMPLETED\t1\tYQ==\n", "MPBK1\n1\n1\t0\t2\t5\t0\tHACKED\t1\tYQ==\n"}) {
            assertThrows(RuntimeException.class, () -> f.backup.importArchive(f.admin, bad.getBytes(java.nio.charset.StandardCharsets.UTF_8)), bad);
        }
    }

    // V17 — CWE-1236
    @Test void v17_csvCellsCannotCarryFormulas() {
        for (String payload : new String[]{"=HYPERLINK(\"http://evil\",\"x\")", "+1+1", "-2+3", "@SUM(1+1)"}) {
            f.ledger.transfer(alice, "bob", "1000", payload, rid());
        }
        String csv = f.export.statementCsv(alice);
        for (String line : csv.split("\n")) {
            assertFalse(line.matches(".*,[=+@-][^,]*$") && !line.matches(".*,-?[0-9]+,[0-9]+,[A-Z]+,.*") , "dong chua cong thuc: " + line);
        }
        assertTrue(csv.contains("'=HYPERLINK"), "cong thuc phai bi vo hieu hoa bang dau '");
        assertTrue(csv.contains("'+1+1") && csv.contains("'-2+3") && csv.contains("'@SUM"));
    }
}
