package vn.phenikaa.minipay.service;

/** Lỗi nghiệp vụ có phân loại; thông báo luôn chung chung, không lộ chi tiết nội bộ (CWE-209). */
public class ServiceException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public ServiceException(String m) { super(m); }

    public static final class NotFound extends ServiceException {
        private static final long serialVersionUID = 1L;
        public NotFound(String m) { super(m); }
    }
    public static final class Forbidden extends ServiceException {
        private static final long serialVersionUID = 1L;
        public Forbidden(String m) { super(m); }
    }
    public static final class Insufficient extends ServiceException {
        private static final long serialVersionUID = 1L;
        public Insufficient() { super("insufficient funds"); }
    }
    public static final class Conflict extends ServiceException {
        private static final long serialVersionUID = 1L;
        public Conflict(String m) { super(m); }
    }
    public static final class Locked extends ServiceException {
        private static final long serialVersionUID = 1L;
        public Locked() { super("too many failed attempts, try later"); }
    }
}
