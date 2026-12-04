package vn.phenikaa.minipay.cli;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Clock;
import java.util.*;
import vn.phenikaa.minipay.core.*;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.service.*;
import vn.phenikaa.minipay.store.*;

/**
 * Giao diện dòng lệnh (CLI) của MiniPay. Dùng chung các dịch vụ với giao diện web.
 * Chạy: java -cp ... vn.phenikaa.minipay.cli.MiniPayCli [--store mem|h2] [--db duong/dan]
 * Có thể đưa lệnh qua stdin (kịch bản): mật khẩu được đọc ở dòng kế tiếp khi không có console.
 */
public final class MiniPayCli {
    private final AuthService auth;
    private final LedgerService ledger;
    private final ExportService export;
    private final BackupService backup;
    private final BufferedReader in;
    private final PrintStream out;
    private final Path dataDir;
    private User session;

    public MiniPayCli(Repository repo, BufferedReader in, PrintStream out, Clock clock, Path dataDir) {
        this.auth = new AuthService(repo, clock);
        this.ledger = new LedgerService(repo, clock);
        this.export = new ExportService(repo, ledger);
        this.backup = new BackupService(repo);
        this.in = in; this.out = out; this.dataDir = dataDir;
    }

    public static void main(String[] args) throws IOException {
        String store = "auto", db = "./data/minipay";
        for (int i = 0; i + 1 < args.length; i++) {
            if (args[i].equals("--store")) store = args[i + 1];
            if (args[i].equals("--db")) db = args[i + 1];
        }
        Repository repo = openRepository(store, db);
        Optional<String> gen = Bootstrap.seed(repo, System.getenv("MINIPAY_ADMIN_PASSWORD"));
        gen.ifPresent(pw -> System.err.println("[init] Mat khau admin duoc sinh ngau nhien (chi hien mot lan): " + pw));
        BufferedReader r = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        new MiniPayCli(repo, r, System.out, Clock.systemUTC(), Path.of("exports")).run();
    }

    static Repository openRepository(String store, String db) {
        boolean wantH2 = store.equals("h2") || store.equals("auto");
        if (wantH2) {
            try {
                Class.forName("org.h2.Driver");
                Path p = Path.of(db).toAbsolutePath();
                Files.createDirectories(p.getParent());
                return new JdbcRepository(new SimpleDataSource("jdbc:h2:file:" + p, "sa", ""));
            } catch (ClassNotFoundException e) {
                if (store.equals("h2")) throw new IllegalStateException("H2 driver not on classpath");
                System.err.println("[warn] Khong co H2 tren classpath: dung kho trong bo nho (du lieu mat khi thoat).");
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return new InMemoryRepository();
    }

    public void run() throws IOException {
        out.println("MiniPay CLI - go 'help' de xem lenh, 'quit' de thoat.");
        String line;
        while (prompt() && (line = in.readLine()) != null) {
            line = line.strip();
            if (line.isEmpty()) continue;
            if (line.equals("quit") || line.equals("exit")) break;
            try {
                dispatch(line);
            } catch (ServiceException | IllegalArgumentException | ArithmeticException e) {
                out.println("error: " + e.getMessage());
            } catch (IOException | RuntimeException e) {
                out.println("error: internal error");        // không in stack trace cho người dùng (CWE-209)
            }
        }
    }

    private boolean prompt() { out.print((session == null ? "guest" : session.name()) + "> "); out.flush(); return true; }

    private char[] readPassword(String label) throws IOException {
        Console c = System.console();
        if (c != null) { char[] p = c.readPassword("%s: ", label); return p == null ? new char[0] : p; }
        out.print(label + ": "); out.flush();
        String s = in.readLine();
        return s == null ? new char[0] : s.toCharArray();
    }

    private User need() {
        if (session == null) throw new ServiceException.Forbidden("login required");
        return session;
    }

    private void dispatch(String line) throws IOException {
        String[] t = line.split("\\s+", 4);
        String cmd = t[0].toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "help" -> help();
            case "register" -> { auth.register(arg(t, 1), readPassword("password")); out.println("registered"); }
            case "login" -> { session = auth.login(arg(t, 1), readPassword("password")); out.println("welcome " + session.name() + " (" + session.role() + ")"); }
            case "logout" -> { session = null; out.println("bye"); }
            case "whoami" -> out.println(session == null ? "guest" : session.name() + " " + session.role());
            case "balance" -> out.println(Money.format(ledger.balance(need())));
            case "deposit" -> { Tx x = ledger.deposit(need(), arg(t, 1), rid()); out.println("deposited, tx " + x.id()); }
            case "transfer" -> {
                String memo = t.length > 3 ? t[3] : "";
                Tx x = ledger.transfer(need(), arg(t, 1), arg(t, 2), memo, rid());
                out.println("tx " + x.id() + " " + x.status() + " amount=" + Money.format(x.amount()) + " fee=" + Money.format(x.fee()));
            }
            case "history" -> {
                String[] a = line.split("\\s+", 3);
                String kw = a.length > 1 ? a[1] : "";
                int page = a.length > 2 ? Integer.parseInt(a[2].strip()) : 0;
                for (Tx x : ledger.history(need(), kw, page, 20)) printTx(x);
            }
            case "tx" -> printTx(ledger.getTx(need(), Long.parseLong(arg(t, 1))));
            case "receipt" -> {
                String[] a = line.split("\\s+", 3);
                out.println(ledger.receipt(need(), Long.parseLong(arg(a, 1)), a.length > 2 ? a[2] : null));
            }
            case "pending" -> ledger.pending(need()).forEach(this::printTx);
            case "approve" -> { Tx x = ledger.approve(need(), Long.parseLong(arg(t, 1))); out.println("tx " + x.id() + " " + x.status()); }
            case "reject" -> { Tx x = ledger.reject(need(), Long.parseLong(arg(t, 1))); out.println("tx " + x.id() + " " + x.status()); }
            case "audit" -> ledger.audit(need()).forEach(out::println);
            case "users" -> ledger.users(need()).forEach(u -> out.println(u.id() + " " + u.name() + " " + u.role()));
            case "export" -> out.println("written " + export.exportToFile(need(), arg(t, 1), dataDir));
            case "backup" -> {
                Path p = dataDir.resolve(safeName(arg(t, 1)) + ".mpbk");
                Files.createDirectories(dataDir);
                Files.write(p, backup.export(need()), StandardOpenOption.CREATE_NEW);
                out.println("backup written " + p);
            }
            case "restore" -> {
                Path p = dataDir.resolve(safeName(arg(t, 1)) + ".mpbk");
                out.println("archive rows: " + backup.importArchive(need(), Files.readAllBytes(p)).size());
            }
            default -> out.println("unknown command; try 'help'");
        }
    }

    private static String safeName(String n) {
        if (!n.matches("[A-Za-z0-9_-]{1,40}")) throw new IllegalArgumentException("bad file name");
        return n;
    }
    private static String arg(String[] t, int i) {
        if (t.length <= i) throw new IllegalArgumentException("missing argument");
        return t[i];
    }
    private static String rid() { return UUID.randomUUID().toString(); }

    private void printTx(Tx x) {
        out.println("#" + x.id() + " " + ledger.nameOf(x.fromAcc()) + " -> " + ledger.nameOf(x.toAcc()) + " "
                + Money.format(x.amount()) + " fee " + x.fee() + " " + x.status() + " | " + SafeLog.sanitize(x.memo()));
    }

    private void help() {
        out.println("""
                register <ten> | login <ten> | logout | whoami
                balance | deposit <so_tien> | transfer <ten> <so_tien> [ghi_chu]
                history [tu_khoa] [trang] | tx <id> | receipt <id> [mau]
                admin: pending | approve <id> | reject <id> | audit | users | backup <ten> | restore <ten>
                export <ten_tep> | quit""");
    }
}
