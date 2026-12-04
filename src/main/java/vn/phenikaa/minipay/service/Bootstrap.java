package vn.phenikaa.minipay.service;

import java.util.Optional;
import vn.phenikaa.minipay.core.PasswordHasher;
import vn.phenikaa.minipay.model.Role;
import vn.phenikaa.minipay.model.User;
import vn.phenikaa.minipay.store.Repository;

/** v0 — V10 (CWE-798): mật khẩu admin mặc định cố định "admin123", không bắt buộc đổi. */
public final class Bootstrap {
    private Bootstrap() { }
    public static final String CLUB = "club";
    public static final String ADMIN = "admin";

    public static Optional<String> seed(Repository repo, String adminPassword) {
        if (repo.findUserByName(CLUB).isEmpty()) {
            User club = repo.createUser(CLUB, "!", Role.SYSTEM);
            repo.createAccount(club.id());
        }
        if (repo.findUserByName(ADMIN).isEmpty()) {
            String pw = (adminPassword == null || adminPassword.isEmpty()) ? "admin123" : adminPassword;   // V10
            repo.createUser(ADMIN, PasswordHasher.hash(pw.toCharArray()), Role.ADMIN);
        }
        return Optional.empty();
    }
}
