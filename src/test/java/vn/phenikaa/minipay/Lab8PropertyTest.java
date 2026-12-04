package vn.phenikaa.minipay;

import static org.junit.jupiter.api.Assertions.*;
import static vn.phenikaa.minipay.TestSupport.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import vn.phenikaa.minipay.core.*;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.InMemoryRepository;

/** Lab 8: kiểm thử thuộc tính và fuzz đơn giản (seed cố định để tái lập). Tương đương Hypothesis/Atheris ở bản Python. */
class Lab8PropertyTest {

    @Test void moneyParseNeverThrowsAnythingButIllegalArgument() {
        Random rnd = new Random(42);
        String alphabet = "0123456789-+.eE xX,\n\u0000٣NaIf";
        for (int i = 0; i < 20_000; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = rnd.nextInt(24); j > 0; j--) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            try {
                long v = Money.parse(sb.toString());
                assertTrue(v >= 1 && v <= Money.MAX_AMOUNT, "ngoai mien: " + v);
            } catch (IllegalArgumentException expected) {
                // hợp lệ: từ chối
            }
        }
    }

    @Test void feeProperties() {
        Random rnd = new Random(7);
        for (int i = 0; i < 50_000; i++) {
            long amount = 1 + (long) (rnd.nextDouble() * rnd.nextDouble() * Money.MAX_AMOUNT);
            long fee = Money.fee(amount);
            assertTrue(fee >= 1, "phi >= 1");
            assertTrue(fee * 10_000 >= amount * Money.FEE_BPS, "lam tron len: phi >= 0.5% so tien");
            assertTrue((fee - 1) * 10_000 < amount * Money.FEE_BPS || fee == Money.MIN_FEE, "khong thu thua qua 1 dong");
            assertTrue(Money.fee(amount) <= Money.fee(amount + 1), "phi khong giam theo so tien");
        }
    }

    @Test void randomOperationsConserveMoneyAndNeverGoNegative() {
        for (long seed = 1; seed <= 5; seed++) {
            Random rnd = new Random(seed);
            Fixture f = new Fixture(new InMemoryRepository());
            List<User> us = new ArrayList<>();
            for (int i = 0; i < 4; i++) us.add(f.member("user" + i, 3_000_000));
            for (int step = 0; step < 400; step++) {
                User a = us.get(rnd.nextInt(us.size())), b = us.get(rnd.nextInt(us.size()));
                String amount = Long.toString(1 + rnd.nextInt(7_000_000));
                try {
                    switch (rnd.nextInt(4)) {
                        case 0 -> { f.ledger.deposit(a, Long.toString(1 + rnd.nextInt(5_000_000)), rid()); }
                        case 1, 2 -> f.ledger.transfer(a, b.name(), amount, "m" + step, rid());
                        default -> {
                            List<Tx> p = f.ledger.pending(f.admin);
                            if (!p.isEmpty()) { Tx t = p.get(rnd.nextInt(p.size())); if (rnd.nextBoolean()) f.ledger.approve(f.admin, t.id()); else f.ledger.reject(f.admin, t.id()); }
                        }
                    }
                } catch (IllegalArgumentException | vn.phenikaa.minipay.service.ServiceException expected) {
                    // từ chối hợp lệ (không đủ tiền, tự chuyển cho mình...)
                }
                for (User u : us) assertTrue(f.ledger.balance(u) >= 0, "so du am sau buoc " + step);
            }
            // nạp thêm được tính vào deposited theo fixture? deposit() trực tiếp không cộng -> tính lại từ sổ cái
            long deposits = 0;
            for (User u : us) for (int p = 0; ; p++) {
                List<Tx> chunk = f.repo.history(f.ledger.accountOf(u).id(), "", p, 100);
                if (chunk.isEmpty()) break;
                for (Tx t : chunk) if (t.fromAcc() == 0) deposits += t.amount();
            }
            assertEquals(deposits, f.repo.totalBalance() + f.ledger.pendingEscrow(), "bao toan tien (seed " + seed + ")");
        }
    }

    @Test void sanitizeNeverLeavesControlCharacters() {
        Random rnd = new Random(99);
        for (int i = 0; i < 20_000; i++) {
            char[] cs = new char[rnd.nextInt(40)];
            for (int j = 0; j < cs.length; j++) cs[j] = (char) rnd.nextInt(0x2100);
            String out = SafeLog.sanitize(new String(cs));
            for (int j = 0; j < out.length(); j++) {
                char c = out.charAt(j);
                assertFalse(Character.isISOControl(c) || Character.getType(c) == Character.FORMAT, "con ky tu dieu khien");
            }
            assertTrue(out.length() <= 200 * 6, "do dai co gioi han");
        }
    }

    @Test void csvCellNeverStartsWithFormulaCharacter() {
        Random rnd = new Random(5);
        String alphabet = "=+-@\t\r ab,\"\n'1";
        for (int i = 0; i < 20_000; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = rnd.nextInt(12); j > 0; j--) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            String cell = Csv.cell(sb.toString());
            String inner = cell.startsWith("\"") ? cell.substring(1) : cell;
            if (!inner.isEmpty()) assertFalse("=+-@\t\r".indexOf(inner.charAt(0)) >= 0, "cong thuc con sot: " + cell);
        }
    }
}
