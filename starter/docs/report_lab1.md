# BÁO CÁO LAB 1 — CHUẨN BỊ, YÊU CẦU BẢO MẬT VÀ ĐÁNH GIÁ RỦI RO (TUẦN 1 · PHA 0–1)

- **Học phần:** Kỹ thuật lập trình an toàn (`CSE703153`) — Phenikaa School of Computing
- **Đề tài:** Đề tài B — **MiniPay** (Ví điện tử nội bộ câu lạc bộ, Java 17 / Spring Boot `3.3.5`)
- **Phiên bản mục tiêu:** `v0` (Baseline — **chưa sửa bất kỳ khuyết tật bảo mật nào**)
- **Ngày thực hiện:** 2026-12-04

---

## 1. Tổng quan công việc đã thực hiện ở Lab 1

| Hạng mục | Nội dung đã thực hiện | Kết quả / Minh chứng |
|---|---|---|
| **1.1. Thiết lập môi trường trên Windows** | Cài đặt/xác nhận **JDK 17** (`17.0.21.1` Eclipse Adoptium) và **Apache Maven `3.9.16`**; cấu hình `JAVA_HOME` và `PATH`. Cấu hình IDE hỗ trợ mở nhiều tab làm việc. | `java -version`, `mvn -v` hoạt động ổn định. |
| **1.2. Khởi tạo Git & Tag baseline `v0`** | Khởi tạo repository Git trong `starter/`, commit toàn bộ mã nguồn gốc v0 chưa chỉnh sửa và gắn nhãn `v0`. | Commit `c692f75` (`65 files changed, 2668 insertions(+)`, nhánh `main`), tag `v0`. |
| **1.3. Chạy ứng dụng web MiniPay v0** | Chạy ứng dụng qua script `scripts/run-web.ps1 starter` (copy sang thư mục tạm ASCII để tránh lỗi đường dẫn tiếng Việt có dấu). | `MiniPayApplication` khởi động trên Tomcat `10.1.31` tại `http://127.0.0.1:8080` (tài khoản v0: `admin` / `admin123`). |
| **1.4. Thiết lập & kiểm tra CI cơ bản** | Kiểm tra workflow GitHub Actions tại `.github/workflows/ci.yml`: tự động kích hoạt khi `push` / `pull_request`, cài JDK 17 (`temurin`), chạy `mvn -B test` và tải lên `target/surefire-reports`. | Đã sẵn sàng trong `.github/workflows/ci.yml`. |
| **1.5. Đo kiểm thử nền (Baseline)** | Chạy `mvn -q test` trên toàn bộ bộ test có sẵn, trích xuất đầy đủ kết quả từ `target/surefire-reports/` để làm số đo "trước". | Tổng `53` test: `9` xanh, `44` đỏ (`42 Failures, 2 Errors`), lưu tại `evidence/lab1/baseline_tests.txt`. |
| **1.6. Chuẩn lập trình an toàn** | Soạn bộ quy tắc lập trình an toàn tham chiếu OWASP ASVS mức 1, CWE Top 25 và SEI CERT C/Java. | Lưu tại `SECURE_CODING.md`. |
| **1.7. Tài sản, Yêu cầu & Abuse cases** | Phân tích bối cảnh, ma trận CIA cho 7 nhóm tài sản, 5 tác nhân đe dọa, 15 yêu cầu bảo mật kiểm chứng được (`SR01–SR15`) và 12 abuse case (`AC-01–AC-12`). | Lưu tại `docs/requirements.md`. |
| **1.8. Sổ đăng ký rủi ro (RMF)** | Chấm điểm xác suất $P \in \{1,2,3\}$ và tác động $T \in \{1,2,3\}$, xếp hạng theo $P \times T$, đưa mọi rủi ro $T=3$ vào nhóm **Cao**, phủ đủ `V01–V19`. | 17 rủi ro (`R01–R17`) lưu tại `docs/risk_register.csv`. |

---

## 2. Bối cảnh hệ thống, Tài sản (CIA) và Tác nhân đe dọa

### 2.1. Bối cảnh và Phạm vi
**MiniPay** là hệ thống ví điện tử nội bộ câu lạc bộ, được xây dựng theo kiến trúc dùng chung lõi (`core/`, `service/`, `store/`, `model/`) cho cả hai giao diện:
- **Giao diện Web:** Spring MVC + Spring Security + Thymeleaf (`web/`).
- **Giao diện dòng lệnh (CLI):** `MiniPayCli` (`cli/`).

Ba vai trò trong hệ thống:
- **MEMBER (Thành viên):** đăng ký, đăng nhập, nạp tiền (tối đa `20.000.000` đồng/lần), chuyển tiền (phí `0,5%`, tối thiểu `1` đồng; giao dịch từ `5.000.000` đồng chờ quản trị duyệt), xem số dư/lịch sử/biên nhận của mình, xuất sao kê CSV (`FR01–FR06`).
- **ADMIN (Quản trị):** duyệt/từ chối giao dịch lớn đang chờ (theo nguyên tắc bốn mắt, không được tự duyệt giao dịch của mình), xem nhật ký kiểm toán, danh sách thành viên, sao lưu và kiểm tra bản sao lưu (`FR04`, `FR07`, `FR08`).
- **SYSTEM (`club`):** tài khoản hệ thống thu phí giao dịch, không được phép đăng nhập.

### 2.2. Tài sản cần bảo vệ và Mục tiêu CIA

| Mã | Tài sản | Bảo mật (C) | Toàn vẹn (I) | Sẵn sàng (A) | Lý do bảo vệ |
|---|---|---|---|---|---|
| **A01** | Số dư tài khoản (`Account.balance`) | Trung bình | **Rất cao** | Cao | Sửa sai hoặc trừ âm gây thất thoát trực tiếp tiền câu lạc bộ. |
| **A02** | Sổ giao dịch (`Tx`) | Trung bình | **Rất cao** | Cao | Bằng chứng chuyển/nhận/phí; không được giả mạo hay rò rỉ sang bên thứ ba. |
| **A03** | Thông tin xác thực (`User.passwordHash`) | **Rất cao** | **Rất cao** | Trung bình | Lộ hoặc bẻ khóa hash (đặc biệt `admin`) dẫn tới chiếm quyền toàn hệ thống. |
| **A04** | Nhật ký kiểm toán (`AuditLog`) | Trung bình | **Rất cao** | Cao | Bằng chứng điều tra sự cố nạp, chuyển, duyệt, đăng nhập; không được chèn dòng giả. |
| **A05** | Hàng đợi chờ duyệt (`PENDING`) | Trung bình | **Cao** | Cao | Duyệt trùng hoặc vượt quyền gây giải ngân sai quy trình. |
| **A06** | Phiên & Bí mật cấu hình (`JSESSIONID`, `MINIPAY_ADMIN_PASSWORD`) | **Rất cao** | **Rất cao** | Trung bình | Chiếm phiên hoặc đoán mật khẩu mặc định cho phép mạo danh thành viên/quản trị. |
| **A07** | Tệp xuất sao kê (`exports/`) & Bản sao lưu (`BackupService`) | Trung bình | **Cao** | Trung bình | Có thể bị lợi dụng để ghi đè file hệ thống (path traversal), CSV injection hoặc RCE. |

### 2.3. Tác nhân đe dọa (Threat Actors)
1. **Thành viên tò mò:** Thử đổi `id` trên URL để đọc giao dịch/biên nhận của người khác hoặc truy cập `/admin`.
2. **Thành viên gian lận:** Khai thác race condition để tiêu quá số dư, nhập số âm, chia nhỏ lệnh `199` đồng để né phí, gửi lặp `requestId`.
3. **Tài khoản bị chiếm:** Mật khẩu yếu/lộ phiên bị kẻ xấu sử dụng để chuyển tiền, duyệt giao dịch, xuất/nhập bản sao lưu.
4. **Kẻ tấn công từ mạng:** Khai thác SQL injection, XSS, CSRF, brute-force, log injection, hoặc H2 console mở sẵn.
5. **Quản trị lạm quyền:** Tự duyệt giao dịch lớn của chính mình, xem giao dịch không ở trạng thái `PENDING`, hoặc nạp bản sao lưu độc hại.

---

## 3. Chuẩn lập trình an toàn (`SECURE_CODING.md`)

Chuẩn lập trình an toàn của nhóm tham chiếu **OWASP ASVS v4.0 Mức 1**, **CWE Top 25** và **SEI CERT Oracle Coding Standard for Java** (ánh xạ từ các quy tắc nền CERT C trong đề bài):

| Quy tắc gốc | CWE | Ý nghĩa | Áp dụng trong MiniPay | Lỗi v0 / Lab |
|---|---|---|---|---|
| **STR31-C / IDS01-J** | CWE-20, 400 | Đủ chỗ, chuẩn hóa và giới hạn chuỗi/kích thước | Chuẩn hóa đầu vào; giới hạn độ dài `username`, `note`, `keyword`, `requestId`, `page`, `size` trong `Validators` | V04 (Lab 3) |
| **FIO30-C / IDS06-J** | CWE-134 | Không đưa dữ liệu người dùng vào format string | Cấm `String.format(templateNguoiDung, ...)` trong `ReceiptTemplate`; thay bằng thay thế placeholder an toàn | V03 (Lab 3) |
| **IDS03-J** | CWE-117 | Làm sạch dữ liệu trước khi ghi log | Loại bỏ/mã hóa `\r`, `\n` và ký tự điều khiển trong `SafeLog` | V01 (Lab 3) |
| **FIO16-J / IDS04-J** | CWE-22 | Ràng buộc đường dẫn tệp trong thư mục an toàn | Allowlist tên tệp, `Path.normalize()` và kiểm tra tiền tố thư mục `exports/` trong `ExportService` | V02 (Lab 3) |
| **IDS00-J** | CWE-89 | Tham số hóa mọi truy vấn SQL | Dùng `PreparedStatement`/`JdbcTemplate` tham số hóa; escape ký tự `%`, `_` trong `LIKE` ở `JdbcRepository` | V05 (Lab 4) |
| **IDS51-J** | CWE-79 | Mã hóa ngữ cảnh HTML đầu ra | Dùng `th:text` thay `th:utext` cho dữ liệu người dùng trong `templates/*.html` | V06 (Lab 4) |
| **MSC62-J** | CWE-916, 328, 307, 204 | Băm mật khẩu chậm có muối; chính sách & khóa tạm | `PBKDF2WithHmacSHA256` (`pbkdf2$iter$salt$hash`), chính sách độ dài/độ mạnh, khóa tạm, thông báo lỗi đồng nhất | V07 (Lab 5) |
| **SEC02-J** | CWE-639, 862, 863 | Kiểm quyền ở tầng dịch vụ & từ chối mặc định | Bảo vệ `/admin/**` ở `SecurityConfig` và kiểm quyền trong `LedgerService` (`getTx` trả `404`, cấm tự duyệt, cấm `club` login) | V08, V11 (Lab 5) |
| **ASVS V4.2.2** | CWE-352 | Chống giả mạo yêu cầu liên trang (CSRF) | Bật CSRF protection trong `SecurityConfig`, kèm `_csrf` trong mọi form `POST` | V09 (Lab 5) |
| **MSC02-J / ASVS V3.4** | CWE-798, 614, 1004, 693 | Bỏ mật khẩu mặc định; bảo vệ cookie & headers | Lấy mật khẩu admin từ `MINIPAY_ADMIN_PASSWORD`; cookie `HttpOnly`, `SameSite=Strict`; bật CSP, `X-Frame-Options`, `nosniff` | V10 (Lab 5, 9) |
| **CON43-C, POS35-C** | CWE-362, 367, 799 | Tránh tranh chấp (TOCTOU) & đảm bảo idempotency | Giao dịch CSDL, khóa hàng theo thứ tự ID chống deadlock, `UPDATE ... WHERE balance >= ?`, `CHECK (balance >= 0)`, idempotent theo `requestId` | V12, V13 (Lab 6) |
| **INT30–33-C / NUM00-J** | CWE-20, 190, 1284, 1339, 682 | Số nguyên an toàn, không dùng `double` cho tiền | Dùng `long` đồng và `Math.addExact`/`subtractExact`; miền `[1, 10^12]`; phí `(amount * 5 + 999) / 1000` (tối thiểu `1` đồng) | V14, V15 (Lab 7) |
| **SER12-J, SER13-J** | CWE-502 | Không giải tuần tự hóa dữ liệu không tin cậy | Dùng định dạng văn bản thuần trong `BackupService`; tắt legacy mặc định và chặn lớp lạ bằng `ObjectInputFilter` | V16 (Lab 7) |
| **ASVS V5.3** | CWE-1236 | Chống CSV Injection | Trong `Csv`, thêm tiền tố `'` nếu ô (sau khi bỏ khoảng trắng/ký tự điều khiển đầu) bắt đầu bằng `=`, `+`, `-`, `@`, `\t`, `\r` | V17 (Lab 7) |
| **ERR01-J / ASVS V14.1** | CWE-209, 489 | Không lộ lỗi nội bộ; tắt công cụ debug | Ẩn stack trace/SQL trong `ErrorAdvice`, tắt H2 console, bind `127.0.0.1` | V18 (Lab 9) |
| **ASVS V14.2** | CWE-1104 | Kiểm soát phụ thuộc CVE, SAST, độ phủ và cổng CI | Tích hợp SpotBugs, JaCoCo, `dependency-check-maven` và `mvn -B verify` trên CI | V19 (Lab 7, 8) |

---

## 4. Yêu cầu bảo mật (Security Requirements)

| Mã | Yêu cầu bảo mật (kiểm chứng được) | Lỗi | Kiểm chứng |
|---|---|---|---|
| **SR01** | Mật khẩu PHẢI lưu bằng hàm băm chậm có muối (`pbkdf2$iter$salt$hash`), có chính sách mật khẩu, khóa tạm khi sai nhiều lần; lỗi đăng nhập không phân biệt sai user hay sai mật khẩu. | V07 | `Lab5AccessTest.v07_*` |
| **SR02** | Giao dịch và biên nhận CHỈ hai bên tham gia (hoặc `ADMIN` với giao dịch `PENDING`) được xem; truy cập trái phép trả về không tồn tại (`404`/`NotFound`). | V08 | `Lab5AccessTest.v08_*`, `WebSecurityTest.v08_*` |
| **SR03** | Mọi truy vấn CSDL PHẢI tham số hóa; wildcard `LIKE` khớp nguyên văn; chặn stacked SQL statements. | V05 | `Lab4InjectionH2Test`, SpotBugs |
| **SR04** | Số dư KHÔNG BAO GIỜ âm; tổng tiền toàn hệ thống bảo toàn dưới tải đồng thời và không deadlock. | V12 | `Lab6RaceTest`, `Lab6RaceH2Test`, `Lab8PropertyTest` |
| **SR05** | Số tiền PHẢI là số nguyên trong `[1, 10^12]` (nạp tối đa `20.000.000` đồng); không dùng `double`, phí tối thiểu `1` đồng (0,5% làm tròn lên). | V14, V15 | `Lab7MoneyAndDataTest.v14_*`, `v15_*`, `Lab8PropertyTest` |
| **SR06** | Mọi `POST` đổi trạng thái PHẢI có bảo vệ CSRF hợp lệ. | V09 | `WebSecurityTest.v09_*` |
| **SR07** | Nạp, chuyển, duyệt, đăng nhập PHẢI ghi nhật ký kiểm toán không giả mạo được (không chứa ký tự xuống dòng/điều khiển). | V01 | `Lab3InputTest.v01_*`, `Lab8PropertyTest.sanitize*` |
| **SR08** | Cùng một yêu cầu (`requestId`) gửi lại KHÔNG tạo giao dịch thứ hai; mỗi giao dịch `PENDING` chỉ được quyết định đúng một lần. | V13 | `Lab6RaceTest.v13_*`, `Lab6RaceH2Test.v13_*` |
| **SR09** | Tên tệp xuất sao kê PHẢI nằm trong thư mục đích hợp lệ, từ chối path traversal. | V02 | `Lab3InputTest.v02_*` |
| **SR10** | Mẫu biên nhận người dùng không được dùng làm chuỗi định dạng; mọi tham số (`page`, `size`, `keyword`, `note`, `username`) PHẢI hợp lệ và giới hạn độ dài. | V03, V04 | `Lab3InputTest.v03_*`, `v04_*` |
| **SR11** | Dữ liệu người dùng hiển thị trên HTML PHẢI được thoát mã an toàn (không dùng `th:utext`). | V06 | `WebSecurityTest.v06_*` |
| **SR12** | Vùng `/admin/**` và thao tác quản trị PHẢI kiểm tra vai trò `ADMIN` ở cả Web và Service; `SYSTEM` (`club`) không thể đăng nhập; `ADMIN` không có mật khẩu cố định. | V10, V11 | `WebSecurityTest.v11_*`, `Lab5AccessTest.v11_*` |
| **SR13** | Cookie phiên PHẢI có `HttpOnly`, `SameSite=Strict`; phản hồi có security headers và mặc định từ chối đường dẫn chưa xác thực. | V10 | `WebCookieTest.v10_*`, `WebSecurityTest.v10_*` |
| **SR14** | Nhập bản sao lưu dùng văn bản thuần; vô hiệu hóa giải tuần tự hóa `ObjectInputStream` mặc định và lọc lớp bằng `ObjectInputFilter`. | V16 | `Lab7MoneyAndDataTest.v16_*` |
| **SR15** | Ô CSV xuất ra PHẢI vô hiệu hóa công thức bảng tính; trang lỗi KHÔNG lộ chi tiết nội bộ, H2 console tắt khi phát hành. | V17, V18, V19 | `Lab7MoneyAndDataTest.v17_*`, `Lab8PropertyTest`, `WebSecurityTest.v18_*`, `mvn verify` |

---

## 5. Kịch bản lạm dụng (Abuse Cases)

Mỗi chức năng chính (`FR01–FR08`) đều có ít nhất một kịch bản lạm dụng cụ thể (đầy đủ chi tiết tại `docs/requirements.md`):

| Mã | Tên kịch bản lạm dụng | Chức năng | Tác nhân | Hậu quả chính | Biện pháp & Lab |
|---|---|---|---|---|---|
| **AC-01** | Rút trùng / Chi tiêu kép (20 lệnh song song từ số dư đủ 9 lệnh) | FR03 | Thành viên gian lận | Tiêu quá số dư, thất thoát tiền | Khóa hàng + giao dịch + `CHECK >= 0` (Lab 6) |
| **AC-02** | Chuyển số âm hoặc tràn số `long` để kéo tiền người khác | FR03 | Thành viên gian lận | Đảo dấu cộng/trừ, sai lệch sổ cái | Miền `[1, 10^12]` + `Math.addExact` (Lab 7) |
| **AC-03** | Đọc biên nhận/giao dịch người khác bằng đổi `id` (IDOR) | FR05 | Thành viên tò mò | Rò rỉ lịch sử tài chính cá nhân | Kiểm tra quyền sở hữu ở `LedgerService`, trả `404` (Lab 5) |
| **AC-04** | Tải lên bản sao lưu tuần tự hóa chứa `EvilPayload` | FR08 | Kẻ tấn công / Admin lạm quyền | RCE / DoS máy chủ qua `ObjectInputStream` | Văn bản thuần + tắt legacy + `ObjectInputFilter` (Lab 7) |
| **AC-05** | Chia nhỏ giao dịch `199` đồng để né phí (Salami) | FR03 | Thành viên gian lận | Phí bị cắt cụt về `0`, thất thu câu lạc bộ | Phí nguyên làm tròn lên tối thiểu `1` đồng (Lab 7) |
| **AC-06** | Chèn `\n` giả mạo dòng `login user=admin` vào nhật ký | FR01, FR07 | Kẻ tấn công / Tài khoản bị chiếm | Làm giả bằng chứng điều tra sự cố | Làm sạch `\r`, `\n`, ký tự điều khiển trong `SafeLog` (Lab 3) |
| **AC-07** | SQL injection (`' OR 1=1 --`) & dò hash SHA-1 không muối | FR01, FR05 | Kẻ tấn công từ mạng | Lộ lịch sử giao dịch, chiếm tài khoản `admin` | Tham số hóa SQL (Lab 4) + `PBKDF2` + khóa tạm (Lab 5) |
| **AC-08** | Nạp vượt `20.000.000` hoặc gửi trùng `requestId` | FR02 | Thành viên gian lận | Vượt hạn mức nạp, cộng tiền 2 lần | Kiểm tra hạn mức (Lab 7) + idempotency (Lab 6) |
| **AC-09** | Duyệt trùng giao dịch `PENDING` hoặc admin tự duyệt giao dịch của mình | FR04, FR07 | Quản trị lạm quyền / Race | Giải ngân nhiều lần, phá vỡ quy tắc bốn mắt | Cập nhật nguyên tử `PENDING` (Lab 6) + kiểm tra bốn mắt (Lab 5) |
| **AC-10** | Stored XSS qua `th:utext` & Format String qua mẫu biên nhận | FR05 | Thành viên gian lận | Đánh cắp phiên hoặc crash chức năng biên nhận | Dùng `th:text` (Lab 4), bỏ `String.format` (Lab 3) |
| **AC-11** | Path traversal `../../evil.csv` & CSV Injection (`=cmd\|...`) | FR06 | Thành viên gian lận | Ghi đè file hệ thống; thực thi lệnh khi mở Excel | Khóa đường dẫn trong `exports/` (Lab 3) + tiền tố `'` CSV (Lab 7) |
| **AC-12** | Truy cập `/admin`, tấn công CSRF, dùng mật khẩu mặc định `admin123` | FR07 | Thành viên tò mò / Mạng | Chiếm toàn quyền quản trị ví | Kiểm tra role `ADMIN`, bật CSRF, bỏ pass mặc định, bật cookie/headers (Lab 5, 9) |

---

## 6. Sổ đăng ký rủi ro theo RMF (`docs/risk_register.csv`)

Thang chấm: Xác suất $P \in \{1, 2, 3\}$, Tác động $T \in \{1, 2, 3\}$, sắp xếp giảm dần theo $P \times T$. Theo quy tắc Lab 1, **mọi rủi ro có $T = 3$ đều xếp vào mức Cao**:

| ID | Mô tả rủi ro | Khuyết tật | CWE | P | T | P×T | Mức độ | Lab khắc phục |
|---|---|---|---|---:|---:|---:|---|---|
| **R01** | Chiếm tài khoản admin qua SQLi/UNION và mật khẩu SHA-1 không muối | V05, V07 | CWE-89, 916, 328 | 3 | 3 | 9 | **Cao** | Lab 4–5 |
| **R02** | Chi tiêu kép và mất cập nhật số dư do TOCTOU, thiếu khóa hàng / `CHECK >= 0` | V12 | CWE-362, 367 | 3 | 3 | 9 | **Cao** | Lab 6 |
| **R03** | Thành viên thường truy cập trái phép `/admin` và nghiệp vụ quản trị | V11 | CWE-862, 863 | 3 | 3 | 9 | **Cao** | Lab 5 |
| **R04** | Chuyển/nạp số âm, số 0 hoặc tràn số `long` làm sai lệch số dư | V14 | CWE-20, 190, 1284 | 3 | 3 | 9 | **Cao** | Lab 7 |
| **R05** | Gửi lặp yêu cầu (không idempotent) và duyệt giao dịch `PENDING` nhiều lần | V13 | CWE-362, 799 | 3 | 3 | 9 | **Cao** | Lab 6 |
| **R06** | Mật khẩu mặc định `admin123`, thiếu cờ cookie, thiếu security headers, bind `0.0.0.0` | V10 | CWE-798, 614, 1004, 693 | 3 | 3 | 9 | **Cao** | Lab 5, Lab 9 |
| **R07** | Thực thi mã từ xa (RCE) / DoS khi nhập sao lưu bằng `ObjectInputStream.readObject` | V16 | CWE-502 | 2 | 3 | 6 | **Cao** | Lab 7 |
| **R08** | Giả mạo yêu cầu liên trang (CSRF) do tắt bảo vệ CSRF | V09 | CWE-352 | 2 | 3 | 6 | **Cao** | Lab 5 |
| **R09** | Chèn mã độc XSS lưu trữ/phản chiếu qua `th:utext` | V06 | CWE-79 | 2 | 3 | 6 | **Cao** | Lab 4 |
| **R10** | Ghi đè tệp ngoài thư mục `exports/` qua path traversal | V02 | CWE-22 | 2 | 3 | 6 | **Cao** | Lab 3 |
| **R11** | Xem trộm giao dịch và biên nhận của thành viên khác qua đổi `id` (IDOR) | V08 | CWE-639 | 3 | 2 | 6 | Trung bình | Lab 5 |
| **R12** | Né phí giao dịch (salami) với các lệnh dưới 200 đồng do dùng `double` | V15 | CWE-1339, 682 | 3 | 2 | 6 | Trung bình | Lab 7 |
| **R13** | Chèn ký tự xuống dòng để giả mạo dòng nhật ký kiểm toán | V01 | CWE-117 | 2 | 2 | 4 | Trung bình | Lab 3 |
| **R14** | Tấn công CSV Injection ở sao kê xuất ra | V17 | CWE-1236 | 2 | 2 | 4 | Trung bình | Lab 7 |
| **R15** | Mở H2 console mặc định và lộ stack trace / thông điệp lỗi nội bộ | V18 | CWE-489, 209 | 2 | 2 | 4 | Trung bình | Lab 9 |
| **R16** | Format string ở mẫu biên nhận và thiếu kiểm tra/giới hạn tham số đầu vào | V03, V04 | CWE-134, 20, 400 | 2 | 2 | 4 | Trung bình | Lab 3 |
| **R17** | Thiếu quét CVE phụ thuộc, phân tích tĩnh SpotBugs, đo độ phủ JaCoCo và cổng CI | V19 | CWE-1104 | 2 | 2 | 4 | Trung bình | Lab 7–8 |

---

## 7. Số đo Baseline (v0 — `mvn -q test`)

Kết quả đo trước khi sửa lỗi (ghi nhận đầy đủ tại `evidence/lab1/baseline_tests.txt` trên commit `c692f75`, JDK `17.0.21.1`, Maven `3.9.16`):
- **Tổng số test:** `53`
- **Xanh (Passed):** `9` (`SmokeTest` 3/3, `ArchitectureRulesTest` 2/2, `Lab6RaceTest` 2/6, `Lab6RaceH2Test` 1/6, `Lab7MoneyAndDataTest` 1/10)
- **Đỏ (Red):** `44` (**`42 Failures` + `2 Errors`**, `0 Skipped`)

| Lớp test | Tổng | Xanh | Đỏ (Failures + Errors) | Lab khắc phục |
|---|---:|---:|---:|---|
| `SmokeTest` | 3 | 3 | 0 | Lab 1 (nền) |
| `ArchitectureRulesTest` | 2 | 2 | 0 | Lab 2 |
| `Lab3InputTest` | 4 | 0 | 4 (`3F + 1E`) | Lab 3 |
| `Lab4InjectionH2Test` | 4 | 0 | 4 (`3F + 1E`) | Lab 4 |
| `Lab5AccessTest` | 6 | 0 | 6 (`6F`) | Lab 5 |
| `Lab6RaceTest` | 6 | 2 | 4 (`4F`) | Lab 6 |
| `Lab6RaceH2Test` | 6 | 1 | 5 (`5F`) | Lab 6 |
| `Lab7MoneyAndDataTest` | 10 | 1 | 9 (`9F`) | Lab 7 |
| `Lab8PropertyTest` | 5 | 0 | 5 (`5F`) | Lab 8 |
| `WebCookieTest` | 1 | 0 | 1 (`1F`) | Lab 5 |
| `WebSecurityTest` | 6 | 0 | 6 (`6F`) | Lab 4, 5, 9 |
| **Tổng cộng** | **53** | **9** | **44 (`42F + 2E`)** | — |

---

## 8. Kết luận Lab 1 và Bước tiếp theo

- **Trạng thái hoàn thành Lab 1:** Đã dựng xong đầy đủ nền tảng repo (`v0`), cấu hình CI, chạy thành công web v0, thu thập số đo baseline chính xác (`9/53` xanh, `44/53` đỏ), hoàn thiện chuẩn lập trình an toàn (`SECURE_CODING.md`), tài sản CIA + `SR01–SR15` + `AC-01–AC-12` (`docs/requirements.md`), và sổ rủi ro `R01–R17` phủ trọn 19 khuyết tật `V01–V19` (`docs/risk_register.csv`).
- **Bước tiếp theo (Lab 2):** Thiết kế an toàn theo nguyên tắc Saltzer–Schroeder, giảm bề mặt tấn công, vẽ DFD mức 1 với ranh giới tin cậy `TB1`/`TB2`, phân tích STRIDE, ARA và viết các quyết định kiến trúc ADR trong `docs/design.md`, kiểm chứng với `ArchitectureRulesTest`.
