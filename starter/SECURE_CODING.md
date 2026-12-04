# Chuẩn lập trình an toàn — MiniPay (Đề tài B)

**Tham chiếu chuẩn:**
- **OWASP ASVS v4.0 — Mức 1 (Level 1)**
- **CWE Top 25 Most Dangerous Software Weaknesses**
- **SEI CERT Oracle Coding Standard for Java** (kèm ánh xạ các quy tắc nền từ CERT C trong đề bài Lab 1)

Mọi thay đổi mã nguồn trong `starter/src/main` từ Lab 3 trở đi phải tuân thủ bộ chuẩn dưới đây và được kiểm chứng bằng unit/integration test + phân tích tĩnh.

---

## 1. Bảng quy tắc lập trình an toàn cho MiniPay

| Quy tắc gốc (CERT / OWASP) | CWE liên quan | Ý nghĩa | Áp dụng cụ thể trong MiniPay | Lỗi v0 / Lab liên quan |
|---|---|---|---|---|
| **STR31-C / IDS01-J / ASVS V5.1** | CWE-20, CWE-400 | Đủ chỗ, chuẩn hóa và giới hạn độ dài/kích thước đầu vào | Chuẩn hóa Unicode (`NFKC`) hoặc cắt khoảng trắng; giới hạn chặt độ dài `username`, `note`, `keyword`, `requestId`, `page`, `size` (tránh DoS phân trang) trong `Validators` | V04 (Lab 3) |
| **FIO30-C / IDS06-J** | CWE-134 | Không đưa dữ liệu người dùng vào chuỗi định dạng (`format string`) | Tuyệt đối không dùng `String.format(templateNguoiDung, ...)` trong `ReceiptTemplate`; chỉ thay thế placeholder cố định (`{id}`, `{amount}`, `{note}`...) bằng nối chuỗi an toàn | V03 (Lab 3) |
| **IDS03-J / ASVS V7.1** | CWE-117 | Làm sạch dữ liệu trước khi ghi nhật ký kiểm toán | Trong `SafeLog`, loại bỏ hoặc mã hóa mọi ký tự xuống dòng (`\r`, `\n`) và ký tự điều khiển (`[\p{Cntrl}]`) từ đầu vào người dùng để chống giả mạo dòng log | V01 (Lab 3) |
| **FIO16-J / IDS04-J / ASVS V12.3** | CWE-22 | Chuẩn hóa và ràng buộc đường dẫn tệp vào thư mục cho phép | Trong `ExportService`, kiểm tra tên tệp theo allowlist, dùng `Path.normalize()` và xác nhận `target.startsWith(baseDir)` để chống path traversal / ghi đè tệp ngoài `exports/` | V02 (Lab 3) |
| **IDS00-J / ASVS V5.3.4** | CWE-89 | Mọi truy vấn CSDL phải tham số hóa | Trong `JdbcRepository`, thay nối chuỗi SQL bằng `PreparedStatement` / `JdbcTemplate` tham số hóa; escape ký tự đại diện `LIKE` (`%`, `_`, `\`) để khớp nguyên văn và chặn stacked statements | V05 (Lab 4) |
| **IDS51-J / ASVS V5.3.3** | CWE-79 | Mã hóa ngữ cảnh đầu ra HTML | Trong các mẫu Thymeleaf (`templates/*.html`), dùng `th:text` thay vì `th:utext` cho mọi dữ liệu từ người dùng (`note`, `keyword`, biên nhận) | V06 (Lab 4) |
| **MSC62-J / ASVS V2.1, V2.2** | CWE-916, CWE-328, CWE-307, CWE-204 | Băm mật khẩu chậm có muối; chính sách mật khẩu, khóa tạm, thông báo lỗi đồng nhất | Trong `PasswordHasher` & `AuthService`, dùng `PBKDF2WithHmacSHA256` (210.000 vòng trong production, format `pbkdf2$iter$salt$hash`), kiểm tra độ dài/độ mạnh mật khẩu, khóa tạm khi sai nhiều lần, không phân biệt "sai user" hay "sai mật khẩu" ở phản hồi ngoài | V07 (Lab 5) |
| **SEC02-J / ASVS V4.1, V4.2** | CWE-639, CWE-862, CWE-863 | Điều hòa hoàn toàn, kiểm tra quyền ở lớp dịch vụ và nguyên tắc từ chối mặc định | Kiểm tra quyền tại cả `SecurityConfig` (`/admin/**` chỉ `ADMIN`, mặc định `authenticated`) và trong `LedgerService` (`getTx` chỉ trả về cho hai bên giao dịch hoặc `ADMIN` với giao dịch `PENDING`; trả 404/NotFound để không lộ ID tồn tại; cấm `ADMIN` tự duyệt giao dịch của mình; cấm `SYSTEM`/`club` đăng nhập) | V08, V11 (Lab 5) |
| **ASVS V4.2.2 (CSRF)** | CWE-352 | Mọi yêu cầu `POST`/thay đổi trạng thái phải có CSRF token | Bật lại CSRF protection trong `SecurityConfig` và kèm `_csrf` token hợp lệ ở mọi form Thymeleaf | V09 (Lab 5) |
| **MSC02-J / ASVS V2.6, V3.4, V14.4** | CWE-798, CWE-614, CWE-1004, CWE-693 | Không hardcode mật khẩu mặc định; bảo vệ cookie phiên và HTTP security headers | Trong `Bootstrap`, lấy mật khẩu admin từ `MINIPAY_ADMIN_PASSWORD` (hoặc sinh ngẫu nhiên tối thiểu ≥ 12 ký tự nếu chưa đặt); bật cookie `HttpOnly`, `SameSite=Strict`, `Secure` (khi HTTPS); cấu hình CSP, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY` | V10 (Lab 5, 9) |
| **CON43-C, POS35-C / ASVS V4.2** | CWE-362, CWE-367, CWE-799 | Tránh tranh chấp dữ liệu (TOCTOU) và đảm bảo tính bất biến/idempotency | Sử dụng giao dịch CSDL (`@Transactional` / transaction JDBC), khóa hàng (`SELECT ... FOR UPDATE` theo thứ tự ID khóa cố định để tránh deadlock), `UPDATE ... WHERE balance >= ?` và ràng buộc `CHECK (balance >= 0)`; kiểm tra `requestId` idempotent cho nạp/chuyển và duyệt 1 lần với trạng thái `PENDING` | V12, V13 (Lab 6) |
| **INT30–33-C / NUM00-J / ASVS V5.1** | CWE-20, CWE-190, CWE-1284, CWE-1339, CWE-682 | Số nguyên an toàn, không dùng `double` cho tiền tệ | Dùng `long` (đơn vị đồng) và `Math.addExact` / `Math.subtractExact` / `Math.multiplyExact`; kiểm miền chặt `[1, 10^12]` (nạp tối đa `20_000_000` đồng) trong `Money`; tính phí 0,5% làm tròn lên nguyên `(amount * 5 + 999) / 1000` (tối thiểu `1` đồng) để chống tấn công salami | V14, V15 (Lab 7) |
| **SER12-J, SER13-J / ASVS V5.5** | CWE-502 | Không giải tuần tự hóa dữ liệu không tin cậy | Trong `BackupService`, tắt định dạng legacy `ObjectInputStream` mặc định; dùng định dạng văn bản thuần có kiểm tra toàn vẹn, và nếu bắt buộc đọc legacy phải dùng `ObjectInputFilter` allowlist chặt chẽ | V16 (Lab 7) |
| **ASVS V5.3 (CSV Injection)** | CWE-1236 | Vô hiệu hóa công thức bảng tính khi xuất CSV | Trong `Csv`, loại bỏ/kiểm tra ký tự đầu ô sau khoảng trắng/ký tự điều khiển; nếu bắt đầu bằng `=`, `+`, `-`, `@`, `\t`, `\r` thì thêm tiền tố `'` để Excel/Calc không thực thi công thức | V17 (Lab 7) |
| **ERR01-J / ASVS V7.4, V14.1** | CWE-209, CWE-489 | Không lộ thông tin nội bộ; tắt công cụ gỡ lỗi ở môi trường chạy thật | Trong `ErrorAdvice` và `application.properties`, trả thông báo lỗi tổng quát cho người dùng (không trả stack trace/SQL/class name), tắt H2 console, lắng nghe `127.0.0.1` | V18 (Lab 9) |
| **ASVS V1.14, V14.2 (Supply Chain & CI)** | CWE-1104 | Kiểm soát phụ thuộc CVE, quét SAST, đo độ phủ và cổng CI | Tích hợp `mvn -B verify` với SpotBugs + JaCoCo và `dependency-check-maven` trên GitHub Actions CI | V19 (Lab 7, 8) |

---

## 2. Nguyên tắc vận hành khi phát triển & kiểm tra
1. **Không tự chế mật mã hoặc bộ phân tích riêng:** Dùng API chuẩn của JDK/Spring Security (`PBKDF2WithHmacSHA256`, `SecureRandom`, `CsrfFilter`).
2. **Bảo vệ nhiều lớp (Defense in Depth):** Xác thực/phân quyền và kiểm tra miền giá trị phải thực hiện cả ở tầng Web (`web/`) lẫn tầng Lõi/Dịch vụ (`core/`, `service/`) và tầng CSDL (`store/`), đảm bảo giao diện CLI (`MiniPayCli`) an toàn ngang với giao diện Web.
3. **Không đưa bí mật vào Git:** Mật khẩu admin, khóa DB, hoặc khóa API kiểm thử cấu hình qua biến môi trường; kiểm tra `.gitignore` không theo dõi `data/`, `exports/`, `*.mv.db`, `.env`.
4. **Quy trình mỗi thay đổi (từ Lab 3–8):** Viết/chạy test tái hiện lỗi trước → sửa tận gốc → chạy `mvn -B test` (sau Lab 7–8 là `mvn -B verify`) → lưu bằng chứng trước/sau vào `evidence/labN/`.
