package vn.phenikaa.minipay.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;
import vn.phenikaa.minipay.core.Csv;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.Repository;

/** v1 — V02 (CWE-22) da sua: danh sach trang, ghep <userId>-<name>.csv, normalize + kiem cha, CREATE_NEW. */
public class ExportService {
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_-]{1,40}");

    private final Repository repo;
    private final LedgerService ledger;

    public ExportService(Repository repo, LedgerService ledger) { this.repo = repo; this.ledger = ledger; }

    public String statementCsv(User actor) {
        Account acc = ledger.accountOf(actor);
        StringBuilder sb = new StringBuilder("id,created_at,from,to,amount,fee,status,memo\n");
        for (int page = 0; page < 100; page++) {
            List<Tx> chunk = repo.history(acc.id(), "", page, 100);
            if (chunk.isEmpty()) break;
            for (Tx t : chunk) {
                sb.append(t.id()).append(',').append(t.createdAt()).append(',')
                  .append(Csv.cell(ledger.nameOf(t.fromAcc()))).append(',').append(Csv.cell(ledger.nameOf(t.toAcc()))).append(',')
                  .append(t.amount()).append(',').append(t.fee()).append(',').append(t.status()).append(',')
                  .append(Csv.cell(t.memo())).append('\n');
            }
        }
        return sb.toString();
    }

    public Path exportToFile(User actor, String name, Path baseDir) throws IOException {
        if (actor == null || baseDir == null || name == null) {
            throw new IllegalArgumentException("invalid export arguments");
        }

        // (a) Chuan hoa NFC truoc khi kiem tra danh sach trang (matches() khop toan chuoi, chan '\n' cuoi)
        String cleanName = Normalizer.normalize(name, Normalizer.Form.NFC);
        if (!SAFE_NAME.matcher(cleanName).matches()) {
            throw new IllegalArgumentException("invalid export file name");
        }

        // (b) May chu ghep ten tep: <userId>-<name>.csv (actor.id() la long nen khong the chua ky tu duong dan)
        String fileName = actor.id() + "-" + cleanName + ".csv";

        // (c) Chuan hoa duong dan va kiem tra thu muc cha dung bang base
        Path base = baseDir.toAbsolutePath().normalize();
        Path target = base.resolve(fileName).normalize();
        if (!base.equals(target.getParent())) {
            throw new IllegalArgumentException("export path escapes base directory");
        }

        String csv = statementCsv(actor);
        Files.createDirectories(base);

        // Ghi nguyen tu CREATE_NEW: chong ghi de, chan symlink trung ten va loai bo TOCTOU
        try {
            Files.writeString(
                target,
                csv,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE
            );
        } catch (FileAlreadyExistsException e) {
            // Lab3InputTest kiem tra nem RuntimeException khi tep da ton tai
            throw new IllegalStateException("export file already exists");
        }
        return target;
    }
}
