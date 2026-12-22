package vn.phenikaa.minipay.service;

import java.time.Clock;
import vn.phenikaa.minipay.core.*;
import vn.phenikaa.minipay.model.*;
import vn.phenikaa.minipay.store.Repository;

/** v0 — V07: không khóa tạm khi sai nhiều lần, thông báo lỗi lộ "user không tồn tại", không chính sách mật khẩu. */
public class AuthService {
    public static final int MAX_FAILS = 5;
    public static final long LOCK_MILLIS = 5 * 60_000L;

    private final Repository repo;
    private final Clock clock;

    public AuthService(Repository repo, Clock clock) { this.repo = repo; this.clock = clock; }

    public User register(String name, char[] password) {
        name = Validators.username(name);
        final String validatedName = name;
        try {
            User u = repo.inTransaction(() -> {
                User created = repo.createUser(validatedName, PasswordHasher.hash(password), Role.MEMBER);
                repo.createAccount(created.id());
                return created;
            });
            repo.audit(clock.instant() + " " + SafeLog.event("register", "user", validatedName));
            return u;
        } catch (Repository.DuplicateUserException e) {
            throw new ServiceException.Conflict("username unavailable");
        }
    }

    public User login(String name, char[] password) {
        User u = repo.findUserByName(name).orElse(null);
        if (u == null) {
            repo.audit(clock.instant() + " " + SafeLog.event("login_failed", "user", name));
            throw new ServiceException.Forbidden("unknown user");          // V07: lộ user có tồn tại hay không
        }
        if (!PasswordHasher.verify(password, u.pwHash())) {
            repo.audit(clock.instant() + " " + SafeLog.event("login_failed", "user", name));
            throw new ServiceException.Forbidden("wrong password");        // V07: không giới hạn số lần thử
        }
        repo.audit(clock.instant() + " " + SafeLog.event("login", "user", name));
        return u;
    }

    public boolean isLocked(String name) { return false; }   // V07: không có khóa tạm
    public void recordFailure(String name) { }
    public void recordSuccess(String name) { }
}
