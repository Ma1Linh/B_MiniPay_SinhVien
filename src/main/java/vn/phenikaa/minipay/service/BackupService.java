package vn.phenikaa.minipay.service;

import java.io.*;
import java.util.*;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.Repository;

/** v0 — V16 (CWE-502): sao lưu bằng Java serialization, nhập bằng ObjectInputStream.readObject không bộ lọc; V11: không kiểm tra quyền. */
public class BackupService {
    public record ArchiveRow(long id, long from, long to, long amount, long fee, String status, long ts, String memo)
            implements Serializable { }

    private final Repository repo;

    public BackupService(Repository repo) { this.repo = repo; }
    public BackupService(Repository repo, boolean legacyEnabled) { this.repo = repo; }   // cờ bị bỏ qua ở v0

    private List<ArchiveRow> snapshot() {
        List<ArchiveRow> rows = new ArrayList<>();
        for (User u : repo.listUsers()) {
            repo.findAccountByUser(u.id()).ifPresent(a -> {
                for (int p = 0; ; p++) {
                    List<Tx> chunk = repo.history(a.id(), "", p, 100);
                    if (chunk.isEmpty()) break;
                    for (Tx t : chunk) if (t.fromAcc() == a.id() || t.fromAcc() == 0)
                        rows.add(new ArchiveRow(t.id(), t.fromAcc(), t.toAcc(), t.amount(), t.fee(), t.status().name(), t.createdAt(), t.memo()));
                }
            });
        }
        return rows;
    }

    public byte[] export(User admin) {
        try { return exportLegacy(admin); } catch (IOException e) { throw new IllegalStateException(e); }
    }

    public byte[] exportLegacy(User admin) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ObjectOutputStream o = new ObjectOutputStream(bos)) { o.writeObject(new ArrayList<>(snapshot())); }
        return bos.toByteArray();
    }

    @SuppressWarnings("unchecked")
    public List<ArchiveRow> importArchive(User admin, byte[] data) {
        try { return importLegacy(admin, data); } catch (IOException e) { throw new IllegalArgumentException("bad backup"); }
    }

    @SuppressWarnings("unchecked")
    public List<ArchiveRow> importLegacy(User admin, byte[] data) throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(data))) {
            return (List<ArchiveRow>) in.readObject();       // V16: readObject chạy mã của lớp bất kỳ TRƯỚC khi ép kiểu
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("unknown class");
        }
    }
}
