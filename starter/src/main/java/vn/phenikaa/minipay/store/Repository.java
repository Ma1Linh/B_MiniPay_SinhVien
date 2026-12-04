package vn.phenikaa.minipay.store;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import vn.phenikaa.minipay.model.*;

/** Lớp truy cập dữ liệu. Có hai cài đặt: InMemoryRepository (kiểm thử, CLI nhẹ) và JdbcRepository (H2). */
public interface Repository {

    /** Ném khi (tài khoản gửi, requestId) đã tồn tại. */
    class DuplicateRequestException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public DuplicateRequestException(String m) { super(m); }
    }
    /** Ném khi tên người dùng đã tồn tại. */
    class DuplicateUserException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public DuplicateUserException(String m) { super(m); }
    }

    User createUser(String name, String pwHash, Role role);
    Optional<User> findUserByName(String name);
    Optional<User> findUser(long id);
    List<User> listUsers();

    Account createAccount(long userId);
    Optional<Account> findAccountByUser(long userId);
    Optional<Account> findAccount(long id);
    /** Khóa các tài khoản theo thứ tự tăng dần của id (tránh deadlock) và trả về số dư mới nhất. Phải gọi trong inTransaction. */
    List<Account> lockAccounts(long... ids);
    void setBalance(long accountId, long newBalance);

    /** Thêm giao dịch và gán id. Ném DuplicateRequestException nếu requestId đã dùng bởi tài khoản gửi. */
    Tx insertTx(Tx tx);
    Optional<Tx> findTx(long id);
    Optional<Tx> findTxByRequest(long fromAcc, String requestId);
    /** Chuyển trạng thái có điều kiện (khóa lạc quan). Trả về true nếu đúng một dòng đổi. */
    boolean transitionTx(long id, TxStatus from, TxStatus to);
    /** Lịch sử của một tài khoản, mới nhất trước; keyword lọc theo ghi chú (có thể rỗng). */
    List<Tx> history(long accountId, String keyword, int page, int size);
    List<Tx> pending();

    void audit(String line);
    List<String> auditLines();

    /** Tổng số dư của mọi tài khoản (dùng kiểm tra bất biến bảo toàn tiền). */
    long totalBalance();

    <T> T inTransaction(Supplier<T> work);
}
