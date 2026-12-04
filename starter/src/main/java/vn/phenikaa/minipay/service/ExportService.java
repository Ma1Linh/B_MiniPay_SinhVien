package vn.phenikaa.minipay.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import vn.phenikaa.minipay.core.Csv;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.Repository;

/** v0 — V02 (CWE-22): tên tệp từ client ghép thẳng vào đường dẫn, ghi đè được; V17: CSV chứa công thức. */
public class ExportService {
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
        Path target = Paths.get(baseDir.toString(), name + ".csv");              // V02: "../../x" thoát khỏi thư mục
        Files.createDirectories(baseDir);
        Files.writeString(target, statementCsv(actor), StandardCharsets.UTF_8);  // V02: ghi đè tệp có sẵn
        return target;
    }
}
