# Yêu cầu bảo mật và Phân tích lạm dụng — MiniPay (Lab 1, v0)

## 1. Bối cảnh và Phạm vi
MiniPay là ứng dụng ví điện tử nội bộ câu lạc bộ (Java 17, Spring Boot `3.3.5`), cung cấp song song giao diện Web (Spring MVC + Security + Thymeleaf) và giao diện CLI (`MiniPayCli`) dùng chung các lớp `core/`, `service/`, `store/`.

Ba vai trò trong hệ thống:
- **MEMBER (Thành viên):** đăng ký, đăng nhập, nạp tiền (tối đa `20.000.000` đồng/lần), chuyển tiền (phí 0,5%, tối thiểu `1` đồng; giao dịch từ `5.000.000` đồng vào trạng thái chờ duyệt), xem số dư/lịch sử/biên nhận của mình, xuất sao kê CSV.
- **ADMIN (Quản trị):** duyệt/từ chối giao dịch lớn đang chờ (không được tự duyệt giao dịch của mình), xem nhật ký kiểm toán, danh sách thành viên, sao lưu và kiểm tra bản sao lưu.
- **SYSTEM (`club`):** tài khoản hệ thống thu phí giao dịch, không được phép đăng nhập.

---

## 2. Tài sản cần bảo vệ và Mục tiêu CIA

| Mã | Tài sản | Bảo mật (C) | Toàn vẹn (I) | Sẵn sàng (A) | Lý do |
|---|---|---|---|---|---|
| **A01** | Số dư tài khoản (`Account.balance`) | Trung bình | **Rất cao** | Cao | Sửa/trừ sai hoặc cho phép âm gây thất thoát trực tiếp tiền câu lạc bộ |
| **A02** | Sổ giao dịch (`Tx`) | Trung bình | **Rất cao** | Cao | Là bằng chứng giao dịch, phí và lịch sử chuyển/nhận; không được giả mạo hoặc rò rỉ cho bên thứ ba |
| **A03** | Thông tin xác thực / Mật khẩu (`User.passwordHash`) | **Rất cao** | **Rất cao** | Trung bình | Lộ hoặc bẻ khóa hash (đặc biệt tài khoản `admin`) dẫn tới chiếm quyền toàn hệ thống |
| **A04** | Nhật ký kiểm toán (`AuditLog`) | Trung bình | **Rất cao** | Cao | Bằng chứng truy vết sự cố nạp, chuyển, duyệt, đăng nhập thất bại; không được chèn dòng giả |
| **A05** | Hàng đợi giao dịch chờ duyệt (`PENDING`) | Trung bình | **Cao** | Cao | Duyệt trùng hoặc vượt quyền duyệt gây giải ngân sai quy trình |
| **A06** | Phiên đăng nhập & Bí mật cấu hình (`JSESSIONID`, `MINIPAY_ADMIN_PASSWORD`) | **Rất cao** | **Rất cao** | Trung bình | Chiếm phiên hoặc đoán mật khẩu mặc định cho phép mạo danh thành viên/quản trị |
| **A07** | Tệp xuất sao kê (`exports/`) & Bản sao lưu (`BackupService`) | Trung bình | **Cao** | Trung bình | Tệp độc hại có thể ghi đè file hệ thống (path traversal), thực thi công thức CSV hoặc deserialization |

### Tác nhân đe dọa (Threat Actors)
1. **Thành viên tò mò:** Người dùng đã đăng nhập, thử thay đổi tham số `id` trên URL/biểu mẫu để xem giao dịch/biên nhận người khác hoặc truy cập `/admin`.
2. **Thành viên gian lận:** Cố tình lợi dụng lỗi logic/tranh chấp để tiêu quá số dư (race condition), chuyển số âm, chia nhỏ giao dịch né phí (salami), hoặc gửi lặp yêu cầu.
3. **Tài khoản bị chiếm:** Kẻ xấu chiếm được phiên hoặc mật khẩu yếu của thành viên/quản trị để thực hiện chuyển tiền, duyệt giao dịch, xuất/nhập bản sao lưu.
4. **Kẻ tấn công từ mạng:** Tác nhân chưa xác thực (hoặc qua trang web độc hại CSRF/XSS) khai thác SQLi, brute-force đăng nhập, giả mạo log, hoặc lợi dụng cấu hình mặc định/H2 console.
5. **Quản trị lạm quyền:** Quản trị viên cố tình tự duyệt giao dịch của chính mình, xem giao dịch không ở trạng thái chờ duyệt, hoặc nạp bản sao lưu chứa payload độc hại.

---

## 3. Yêu cầu bảo mật (Security Requirements — kiểm chứng được)

| Mã | Yêu cầu bảo mật | Lỗi liên quan | Kiểm chứng (Test / Công cụ) |
|---|---|---|---|
| **SR01** | Mật khẩu PHẢI lưu bằng hàm băm chậm có muối (`PBKDF2`, định dạng `pbkdf2$iter$salt$hash`), áp dụng chính sách độ mạnh và khóa tạm khi sai nhiều lần; thông báo đăng nhập sai KHÔNG phân biệt "sai user" hay "sai mật khẩu". | V07 | `Lab5AccessTest.v07_*` |
| **SR02** | Giao dịch và biên nhận CHỈ hai bên tham gia (hoặc `ADMIN` đối với giao dịch `PENDING`) được xem; yêu cầu trái phép PHẢI trả về không tồn tại (`404`/`NotFound`). | V08 | `Lab5AccessTest.v08_*`, `WebSecurityTest.v08_*` |
| **SR03** | Mọi truy vấn CSDL PHẢI tham số hóa; ký tự đại diện `LIKE` (`%`, `_`) PHẢI khớp nguyên văn và không cho phép stacked SQL statements. | V05 | `Lab4InjectionH2Test` (`v05_*`), SpotBugs |
| **SR04** | Số dư tài khoản KHÔNG BAO GIỜ âm; tổng tiền toàn hệ thống được bảo toàn dưới mọi thao tác đồng thời và không deadlock. | V12 | `Lab6RaceTest`, `Lab6RaceH2Test`, `Lab8PropertyTest` |
| **SR05** | Số tiền PHẢI là số nguyên (`long` đồng) trong miền `[1, 10^12]` (nạp tối đa `20.000.000` đồng); không dùng `double` tính phí, giao dịch nhỏ vẫn nộp phí tối thiểu `1` đồng (0,5% làm tròn lên). | V14, V15 | `Lab7MoneyAndDataTest.v14_*`, `v15_*`, `Lab8PropertyTest` |
| **SR06** | Mọi yêu cầu `POST` làm thay đổi trạng thái PHẢI có bảo vệ CSRF hợp lệ (`_csrf`). | V09 | `WebSecurityTest.v09_*` |
| **SR07** | Nạp, chuyển, duyệt và đăng nhập PHẢI ghi nhật ký kiểm toán không giả mạo được (loại bỏ/mã hóa ký tự xuống dòng và điều khiển). | V01 | `Lab3InputTest.v01_*`, `Lab8PropertyTest.sanitize*` |
| **SR08** | Cùng một yêu cầu (`requestId`) gửi lại KHÔNG được tạo giao dịch thứ hai; mỗi giao dịch `PENDING` chỉ được quyết định (duyệt/từ chối) đúng một lần. | V13 | `Lab6RaceTest.v13_*`, `Lab6RaceH2Test.v13_*` |
| **SR09** | Tên tệp xuất sao kê PHẢI bị giới hạn trong thư mục đích an toàn; từ chối path traversal (`..`, `/`, `\`). | V02 | `Lab3InputTest.v02_*` |
| **SR10** | Mẫu biên nhận người dùng nhập KHÔNG được dùng làm chuỗi định dạng `String.format`; mọi đầu vào (`page`, `size`, `keyword`, `note`, `username`, `requestId`) PHẢI được kiểm tra/chuẩn hóa. | V03, V04 | `Lab3InputTest.v03_*`, `v04_*` |
| **SR11** | Mọi dữ liệu người dùng hiển thị trên giao diện HTML PHẢI được mã hóa ngữ cảnh (không dùng `th:utext` thô) để chống XSS. | V06 | `WebSecurityTest.v06_*` |
| **SR12** | Vùng quản trị (`/admin/**`) và nghiệp vụ quản trị PHẢI kiểm tra vai trò `ADMIN` ở cả Web và Service; `SYSTEM` (`club`) không thể đăng nhập; `ADMIN` không có mật khẩu mặc định cố định. | V10, V11 | `WebSecurityTest.v11_*`, `Lab5AccessTest.v11_*` |
| **SR13** | Cookie phiên PHẢI đặt `HttpOnly` và `SameSite=Strict`; phản hồi HTTP PHẢI có các header bảo mật (`X-Content-Type-Options`, `X-Frame-Options`, `CSP`...) và mặc định từ chối đường dẫn chưa xác thực. | V10 | `WebCookieTest.v10_*`, `WebSecurityTest.v10_*` |
| **SR14** | Nhập bản sao lưu PHẢI dùng định dạng văn bản thuần an toàn; giải tuần tự hóa `ObjectInputStream` mặc định bị vô hiệu hóa và chặn lớp lạ bằng `ObjectInputFilter`. | V16 | `Lab7MoneyAndDataTest.v16_*` |
| **SR15** | Ô dữ liệu CSV xuất ra PHẢI vô hiệu hóa ký tự kích hoạt công thức (`=`, `+`, `-`, `@`, `\t`, `\r`) kể cả khi đứng sau khoảng trắng/ký tự điều khiển; trang lỗi KHÔNG lộ stack trace hay chi tiết nội bộ, H2 console tắt khi phát hành. | V17, V18, V19 | `Lab7MoneyAndDataTest.v17_*`, `Lab8PropertyTest`, `WebSecurityTest.v18_*`, `mvn verify` |

---

## 4. Abuse Cases (bao phủ toàn bộ chức năng FR01–FR08)

### AC-01 — Rút trùng / Chi tiêu kép (FR03: Chuyển tiền)
- **Ai:** Thành viên gian lận.
- **Mục đích:** Tiêu quá số dư hiện có trong ví.
- **Các bước:** Mở tài khoản có số dư đủ cho 9 lệnh chuyển tiền, dùng script gửi 20 yêu cầu `POST /transfer` (hoặc gọi `transfer` song song) cùng một thời điểm trước khi giao dịch đầu kịp trừ số dư.
- **Hậu quả:** Số dư bị trừ âm hoặc nhiều giao dịch thành công hơn tiền thật → thất thoát tiền của câu lạc bộ.
- **Biện pháp & Kiểm chứng:** Khóa hàng + giao dịch CSDL + ràng buộc `CHECK (balance >= 0)` (SR04, `Lab6RaceTest`, `Lab6RaceH2Test`, Lab 6).

### AC-02 — Chuyển số âm để "kéo" tiền người khác (FR03: Chuyển tiền)
- **Ai:** Thành viên gian lận.
- **Mục đích:** Tăng số dư của mình bằng cách trừ tiền từ tài khoản nạn nhân.
- **Các bước:** Gửi yêu cầu chuyển tiền với tham số `amount = -100000` (hoặc số cực lớn gây tràn `long`).
- **Hậu quả:** Phép cộng/trừ đảo dấu làm người gửi nhận tiền từ người nhận, hoặc tràn số dẫn tới sai lệch sổ cái.
- **Biện pháp & Kiểm chứng:** Kiểm tra miền số nguyên dương `[1, 10^12]` và dùng `Math.addExact`/`Math.subtractExact` (SR05, `Lab7MoneyAndDataTest.v14_*`, Lab 7).

### AC-03 — Đọc biên nhận/giao dịch người khác bằng đổi `id` (FR05: Xem lịch sử, biên nhận)
- **Ai:** Thành viên tò mò.
- **Mục đích:** Xem thông tin giao dịch, số tiền và ghi chú riêng tư của thành viên khác.
- **Các bước:** Đăng nhập bằng tài khoản A, truy cập `/tx/{id}` và thay đổi lần lượt `id` thành mã giao dịch thuộc về B và C.
- **Hậu quả:** Rò rỉ dữ liệu tài chính cá nhân (IDOR) và giúp kẻ tấn công liệt kê giao dịch trong hệ thống.
- **Biện pháp & Kiểm chứng:** Kiểm tra quyền sở hữu ở `LedgerService.getTx` và trả HTTP `404` khi không thuộc hai bên (SR02, `Lab5AccessTest.v08_*`, `WebSecurityTest.v08_*`, Lab 5).

### AC-04 — Tải lên bản sao lưu độc hại (FR08: Sao lưu & kiểm tra bản sao lưu)
- **Ai:** Kẻ tấn công chiếm quyền quản trị hoặc quản trị lạm quyền.
- **Mục đích:** Thực thi mã từ xa (RCE) hoặc gây từ chối dịch vụ (DoS) trên máy chủ.
- **Các bước:** Tạo payload byte tuần tự hóa Java chứa gadget class nguy hiểm (`EvilPayload`) và nạp vào chức năng khôi phục/kiểm tra bản sao lưu (`BackupService`).
- **Hậu quả:** Máy chủ thực thi mã tùy ý hoặc cạn kiệt tài nguyên khi `ObjectInputStream.readObject()` giải tuần tự hóa dữ liệu không tin cậy.
- **Biện pháp & Kiểm chứng:** Tắt định dạng nhị phân legacy mặc định, dùng định dạng văn bản thuần, áp dụng `ObjectInputFilter` nếu cần đọc legacy (SR14, `Lab7MoneyAndDataTest.v16_*`, Lab 7).

### AC-05 — Chia nhỏ giao dịch 199 đồng để né phí (FR03: Chuyển tiền — Salami attack)
- **Ai:** Thành viên gian lận.
- **Mục đích:** Chuyển lượng lớn giao dịch nhỏ mà không mất phí giao dịch cho câu lạc bộ.
- **Các bước:** Thực hiện hàng loạt lệnh chuyển `199` đồng hoặc `1` đồng khi công thức phí dùng `double` rồi ép kiểu cắt cụt `(long) (amount * 0.005) == 0`.
- **Hậu quả:** Toàn bộ giao dịch nhỏ bị miễn phí 0 đồng, thất thu phí hệ thống.
- **Biện pháp & Kiểm chứng:** Tính phí bằng số nguyên làm tròn lên, tối thiểu `1` đồng (SR05, `Lab7MoneyAndDataTest.v15_*`, Lab 7).

### AC-06 — Chèn dòng giả vào nhật ký kiểm toán (FR01, FR07: Đăng nhập & Nhật ký)
- **Ai:** Kẻ tấn công từ mạng hoặc tài khoản bị chiếm.
- **Mục đích:** Che giấu hành vi xâm nhập hoặc tạo bằng chứng giả đổ lỗi cho `admin`.
- **Các bước:** Nhập chuỗi chứa ký tự xuống dòng (`evil\n2026-01-01T00:00:00Z login user=admin`) vào tên đăng nhập khi thử đăng nhập thất bại hoặc vào ghi chú giao dịch.
- **Hậu quả:** Tệp/bảng nhật ký bị chèn thêm dòng sự kiện giả, làm sai lệch điều tra sự cố.
- **Biện pháp & Kiểm chứng:** Loại bỏ/thay thế `\r`, `\n` và ký tự điều khiển trong `SafeLog` (SR07, `Lab3InputTest.v01_*`, Lab 3).

### AC-07 — Chiếm tài khoản qua SQL Injection & dò mật khẩu (FR01: Đăng nhập & FR05: Tìm kiếm)
- **Ai:** Kẻ tấn công từ mạng.
- **Mục đích:** Đăng nhập trái phép dưới quyền `admin` hoặc đọc trộm giao dịch của người dùng khác qua ô tìm kiếm lịch sử.
- **Các bước:** Nhập payload `' OR '1'='1` vào tra cứu người dùng hoặc `' OR 1=1 --` vào từ khóa tìm kiếm lịch sử; trích xuất hash SHA-1 không muối để bẻ khóa ngoại tuyến.
- **Hậu quả:** Lộ toàn bộ lịch sử giao dịch và mất quyền kiểm soát hệ thống.
- **Biện pháp & Kiểm chứng:** Tham số hóa SQL và escape wildcard `LIKE` (SR03, `Lab4InjectionH2Test`, Lab 4); dùng `PBKDF2` có muối + khóa tạm đăng nhập (SR01, `Lab5AccessTest`, Lab 5).

### AC-08 — Nạp tiền vượt hạn mức / Gửi lặp yêu cầu (FR02: Nạp tiền)
- **Ai:** Thành viên gian lận.
- **Mục đích:** Nạp số tiền vượt ngưỡng `20.000.000` đồng/lần hoặc nhân đôi số tiền nạp khi mạng lag/nhấn đúp.
- **Các bước:** Gửi yêu cầu nạp với `amount > 20_000_000` hoặc gửi song song cùng một `requestId` nhiều lần.
- **Hậu quả:** Sai lệch quy định hạn mức ví và cộng tiền hai lần cho một yêu cầu nạp.
- **Biện pháp & Kiểm chứng:** Ràng buộc hạn mức nạp trong `Money` (SR05) và kiểm tra idempotency theo `requestId` (SR08, `Lab6RaceTest.v13_depositIsIdempotentToo`, Lab 6).

### AC-09 — Duyệt trùng giao dịch lớn hoặc tự duyệt giao dịch của mình (FR04 & FR07: Duyệt giao dịch)
- **Ai:** Quản trị lạm quyền hoặc thành viên khai thác race condition.
- **Mục đích:** Giải ngân một giao dịch `PENDING` nhiều lần hoặc quản trị tự duyệt khoản chuyển tiền lớn do mình tạo.
- **Các bước:** Gửi đồng thời nhiều yêu cầu duyệt cho cùng một `txId` đang `PENDING`, hoặc tài khoản `ADMIN` gửi duyệt cho giao dịch mà chính tài khoản đó là người gửi/nhận.
- **Hậu quả:** Tiền bị cộng nhiều lần cho người nhận hoặc phá vỡ nguyên tắc kiểm soát bốn mắt.
- **Biện pháp & Kiểm chứng:** Chuyển trạng thái nguyên tử (`UPDATE ... WHERE status = 'PENDING'`), kiểm tra quy tắc bốn mắt ở `LedgerService` (SR08, SR12, `Lab6RaceTest.v13_pendingTransactionIsDecidedOnce`, Lab 5–6).

### AC-10 — Chèn mã độc XSS & Format String vào ghi chú/biên nhận (FR05: Xem lịch sử, biên nhận)
- **Ai:** Thành viên gian lận / Kẻ tấn công.
- **Mục đích:** Đánh cắp phiên hoặc làm sập chức năng xem biên nhận của nạn nhân/quản trị.
- **Các bước:** Gửi ghi chú chứa `<script>...</script>` (XSS lưu trữ) hoặc mẫu biên nhận chứa `%1$s%d%n` (Format string).
- **Hậu quả:** Trình duyệt nạn nhân thực thi JavaScript trái phép (kết hợp CSRF nếu thiếu token/cookie cờ bảo vệ) hoặc gây lỗi `IllegalFormatConversionException` (DoS).
- **Biện pháp & Kiểm chứng:** Thay `th:utext` bằng `th:text` (SR11, `WebSecurityTest.v06_*`), bỏ `String.format` trên mẫu người dùng (SR10, `Lab3InputTest.v03_*`).

### AC-11 — Ghi đè tệp hệ thống & CSV Injection khi xuất sao kê (FR06: Xuất sao kê CSV)
- **Ai:** Thành viên gian lận.
- **Mục đích:** Ghi tệp ra ngoài thư mục `exports/` (path traversal) hoặc thực thi lệnh trên máy quản trị/thành viên khi mở file CSV bằng Excel.
- **Các bước:** Truyền tên tệp `../../evil.csv` khi xuất sao kê, hoặc đặt ghi chú chuyển tiền bắt đầu bằng `=cmd|'/C calc'!A0` (hoặc có khoảng trắng/ký tự điều khiển đứng trước dấu `=`).
- **Hậu quả:** Tạo/ghi đè tệp ngoài vùng cho phép hoặc thực thi công thức độc hại trên máy người mở báo cáo.
- **Biện pháp & Kiểm chứng:** Kiểm tra đường dẫn chuẩn hóa thuộc `exports/` (SR09, `Lab3InputTest.v02_*`) và tiền tố `'` vô hiệu hóa công thức CSV (SR15, `Lab7MoneyAndDataTest.v17_*`, `Lab8PropertyTest`).

### AC-12 — Truy cập vùng quản trị, tấn công CSRF & lợi dụng cấu hình mặc định (FR07: Quản trị hệ thống)
- **Ai:** Thành viên tò mò / Kẻ tấn công từ mạng.
- **Mục đích:** Vào trang `/admin` để duyệt giao dịch/xem nhật ký hoặc lừa `admin` bấm liên kết giả mạo thực hiện hành động trái phép.
- **Các bước:** Đăng nhập bằng tài khoản `MEMBER` rồi gọi thẳng `GET /admin`; dùng `admin` / `admin123` đăng nhập; hoặc tạo form ẩn trên trang ngoài `POST` vào endpoint MiniPay khi CSRF bị tắt.
- **Hậu quả:** Chiếm toàn quyền quản trị ví điện tử.
- **Biện pháp & Kiểm chứng:** Bảo vệ `/admin/**` theo vai trò `ADMIN`, bật CSRF, bỏ mật khẩu mặc định `admin123`, bật cờ cookie & security headers (SR06, SR12, SR13, Lab 5 & Lab 9).
