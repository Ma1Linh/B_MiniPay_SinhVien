# BÁO CÁO LAB 3 — ĐẦU VÀO, CHUỖI ĐỊNH DẠNG, ĐƯỜNG DẪN, NHẬT KÝ

- **Học phần:** Kỹ thuật lập trình an toàn (`CSE703153`)
- **Đề tài:** MiniPay — Java 17 / Spring Boot `3.3.5`
- **Phiên bản đạt:** v1 (khắc phục V01–V04)
- **Ngày tổng hợp:** 2026-12-22

## 1. Phạm vi và tiêu chí hoàn thành

Đối chiếu yêu cầu trong `labs/Lab3.md`, mã nguồn đã sửa trong `starter/`, bằng chứng kiểm thử trước/sau tại `starter/evidence/lab3/` và sổ rủi ro `starter/docs/risk_register.csv`. Tiêu chí hoàn thành Lab 3 gồm: khắc phục V01–V04 (`SafeLog`, `ExportService`, `ReceiptTemplate`, `Validators` kèm điểm gọi ở tầng dịch vụ), `Lab3InputTest` đạt 4/4 xanh, có bảng triage V01–V04 và gắn tag `v1` trên `main`.

## 2. Xử lý đầu vào và chuỗi

Nguyên nhân gốc của nhóm lỗ hổng V01–V04 là dữ liệu không tin cậy bị trình xử lý hiểu nhầm thành cấu trúc hoặc lệnh khác (xuống dòng giả mạo nhật ký, đường dẫn thoát thư mục, chỉ thị định dạng trong `String.format`, tham số không giới hạn độ dài hoặc phạm vi). Nhóm áp dụng thống nhất các nguyên tắc phòng thủ:

- **Chuẩn hóa trước, kiểm tra danh sách trắng sau:** `Validators.canonical()` chuẩn hóa Unicode `Normalizer.Form.NFC`, kiểm tra độ dài tối đa và từ chối ký tự điều khiển (`Character.isISOControl`) lẫn ký tự định dạng (`Character.FORMAT`). Các mẫu định danh dùng `Matcher.matches()` toàn chuỗi (`username`: `[A-Za-z0-9._-]{3,32}`, `requestId`: `[A-Za-z0-9-]{8,36}`, tên tệp xuất sao kê: `[A-Za-z0-9_-]{1,40}`), tránh bẫy `find()` hoặc neo `$` khớp trước `\n` cuối.
- **Loại bỏ thực thi chuỗi định dạng từ người dùng:** `ReceiptTemplate.render()` không dùng `String.format` trên mẫu đầu vào mà chỉ thay các chỗ trống cố định `${from}`, `${to}`, `${amount}`, `${id}` bằng `Matcher.appendReplacement` kèm `Matcher.quoteReplacement`.
- **Phòng thủ đường dẫn nhiều lớp và ghi nguyên tử:** `ExportService.exportToFile()` chuẩn hóa NFC và lọc tên theo danh sách trắng, tự ghép `<userId>-<name>.csv` (`actor.id()` là kiểu `long`), chuẩn hóa `toAbsolutePath().normalize()`, xác minh `base.equals(target.getParent())` và ghi bằng `StandardOpenOption.CREATE_NEW` để chống ghi đè, chặn symlink trùng tên và loại bỏ TOCTOU.
- **Ghi nhật ký có cấu trúc và làm sạch:** `SafeLog.event()` ghi tên sự kiện cố định cùng các cặp `khóa=giá trị`, mọi giá trị đều đi qua `SafeLog.sanitize()` (thay `\n`, `\r`, `\t` thành dạng thoát, thay ký tự điều khiển/định dạng thành `\uXXXX`, cắt tối đa 200 ký tự).
- **Hạng mục giữ lại cho các Lab sau (ngoài phạm vi V01–V04):** chính sách mật khẩu trong `Validators.password()` (V07), kiểm tra `requestId` chống gửi lặp (V13), xác thực số tiền bằng `Money.parse()` (V14) và chống CSV injection (V17).

## 3. Bảng triage V01–V04

| Mã / CWE | Tệp liên quan | Nguyên nhân gốc (v0) | Cách khắc phục (v1) | Kiểm thử xác nhận | Rủi ro | Trạng thái |
|---|---|---|---|---|---|---|
| **V01** (`CWE-117`) | `core/SafeLog.java` | Dữ liệu người dùng chèn trực tiếp `\n`/`\r` vào dòng audit log, cho phép giả mạo dòng nhật ký. | `SafeLog.sanitize()` trả `"null"` khi đầu vào `null`, thoát `\n`, `\r`, `\t`, mã hóa ký tự `isISOControl`/`FORMAT` thành `\u%04x` và cắt tối đa `MAX = 200` ký tự; `SafeLog.event()` và `SafeLog.info()` luôn đi qua `sanitize()`. | `Lab3InputTest.v01_logLinesCannotBeForged` (PASS) | `R13` | Đã sửa (`v1`) |
| **V02** (`CWE-22`) | `service/ExportService.java` | Tên tệp xuất sao kê không được lọc và ghép an toàn, cho phép path traversal (`../`, `..\`, đường dẫn tuyệt đối, NUL) và ghi đè tệp. | Chuẩn hóa NFC và kiểm tra danh sách trắng `[A-Za-z0-9_-]{1,40}` bằng `matches()`; máy chủ ghép `<userId>-<name>.csv`; kiểm tra `base.equals(target.getParent())` sau `toAbsolutePath().normalize()`; ghi nguyên tử bằng `CREATE_NEW`, bắt `FileAlreadyExistsException` và ném `IllegalStateException`. | `Lab3InputTest.v02_exportRejectsPathTraversal` (PASS) | `R10` | Đã sửa (`v1`) |
| **V03** (`CWE-134`) | `core/ReceiptTemplate.java` | Mẫu biên nhận do người dùng nhập đi qua `String.format`, gây `IllegalFormatConversionException` (`%d`, `%n`, `%999999999d`) và rủi ro lộ đối số/tốn tài nguyên. | Gọi `Validators.canonical(template, 200, false)`, bỏ hẳn `String.format`, dùng regex `\$\{(from\|to\|amount\|id)}` thay đúng 4 chỗ trống bằng `Matcher.quoteReplacement(v == null ? "" : v)`. | `Lab3InputTest.v03_receiptTemplateIsNotAFormatString` (PASS) | `R16` | Đã sửa (`v1`) |
| **V04** (`CWE-20`, `CWE-400`) | `core/Validators.java`, `service/LedgerService.java`, `service/AuthService.java` | Thiếu chuẩn hóa và kiểm tra biên cho `page`, `pageSize`, `keyword`, `memo`, `username`; sau khi thêm `Validators`, `LedgerService.transfer()` và `AuthService.register()` vẫn chưa gọi `Validators.memo()` và `Validators.username()`. | Cài đặt `canonical`, `username`, `memo`, `requestId`, `keyword`, `page` (`0..10000`), `pageSize` (`1..100`) trong `Validators`; gọi `keyword`/`page`/`pageSize` trong `LedgerService.history()`, `Validators.memo(memo)` trong `LedgerService.transfer()` và `Validators.username(name)` trong `AuthService.register()`. | `Lab3InputTest.v04_parametersAreValidated` (PASS) | `R16` | Đã sửa (`v1`) |

## 4. Quy trình nhóm, commit và review chéo

| Commit / PR | Người thực hiện | Phạm vi | Ghi chú review |
|---|---|---|---|
| `2918c2b` | `Ma1Linh` | `SafeLog.java` (V01), `ReceiptTemplate.java` (V03), `Validators.java` (V04) và `evidence/lab3/before.txt`. | Push trực tiếp lên `main`; sau khi ghép với PR #1 còn `v04_parametersAreValidated` fail ở dòng 62 do tầng dịch vụ chưa gọi `Validators.memo`/`username`. |
| PR #1 (`0c05ad9` → merge `9fc9645`) | `ahhiep2006-creator` | `ExportService.java` (V02 — nhánh `fix/lab3-v02-export`). | Đã merge vào `main` trước khi ghi nhận Approve chính thức trên GitHub; đã gửi link nhờ đồng đội xem lại và comment xác nhận. |
| PR #2 (`5da8979` → merge b22afa6) | `ahhiep2006-creator` | `LedgerService.java` và `AuthService.java` (nhánh `fix/lab3-v04-services`, gắn reviewer `Ma1Linh`). | đã merge vào main khi chưa ghi nhận Approve chính thức trên GitHub; đã gửi link nhờ đồng đội xem lại và comment xác nhận. |

## 5. Kết quả kiểm thử trước và sau

- **Trước khi sửa (`v0` — `evidence/lab3/before.txt`):** `Tests run: 4, Failures: 3, Errors: 1, Skipped: 0`
  - `v01_logLinesCannotBeForged` (dòng 27): `FAILURE` — dòng audit chứa xuống dòng.
  - `v02_exportRejectsPathTraversal` (dòng 36): `FAILURE` — không ném `IllegalArgumentException`.
  - `v03_receiptTemplateIsNotAFormatString` (dòng 46): `ERROR` — `IllegalFormatConversion d != java.lang.String`.
  - `v04_parametersAreValidated` (dòng 56): `FAILURE` — không ném `IllegalArgumentException`.
- **Sau khi sửa (`v1` — `evidence/lab3/after.txt`, hoàn tất lúc `2026-12-22T01:46:01+07:00`):**
  - Lệnh: `mvn -B test "-Dtest=Lab3InputTest"`
  - Kết quả: **`Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`).**
- **Kiểm tra hồi quy kiến trúc:**
  - Lệnh: `mvn -B test "-Dtest=ArchitectureRulesTest"`
  - Kết quả: **`Tests run: 3, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`).**

*(Lưu ý định dạng: `evidence/lab3/before.txt` được lưu trước đó ở dạng Git nhận diện nhị phân nên được giữ nguyên không sửa; `evidence/lab3/after.txt` được lưu chuẩn UTF-8 không BOM.)*

## 6. Cập nhật sổ rủi ro và trạng thái hoàn thành

Đã bổ sung cột `TrangThai` vào `docs/risk_register.csv` (giữ nguyên toàn bộ 13 cột gốc):

- **`R10` (V02), `R13` (V01), `R16` (V03, V04):** `Da sua (Lab 3, v1)`.
- **`R18` (hạ tầng/vận hành H2):** `Theo doi van hanh`.
- **Các mục còn lại (`R01`–`R09`, `R11`–`R12`, `R14`–`R15`, `R17`):** `Chua sua (Lab sau)`.

Mã nguồn V01–V04, `evidence/lab3/after.txt`, báo cáo này và bảng sổ rủi ro cập nhật được hoàn tất trên nhánh `main` và đánh dấu phiên bản bằng tag **`v1`**. Các bài kiểm thử của Lab 4–8 (V05–V19) chưa nằm trong phạm vi bản `v1`.
