# BÁO CÁO LAB 4 — SQL INJECTION VÀ XSS

- **Học phần:** Kỹ thuật lập trình an toàn (`CSE703153`)
- **Đề tài:** MiniPay — Java 17 / Spring Boot `3.3.5`
- **Phiên bản đạt:** v2 (khắc phục V05–V06) [xác nhận đã gắn tag `v2` chưa]
- **Ngày tổng hợp:** 2026-12-30

## 1. Phạm vi và tiêu chí hoàn thành

Đối chiếu yêu cầu trong `labs/Lab4.md`, mã nguồn đã sửa trong `starter/`, bằng chứng kiểm thử trước/sau tại `starter/evidence/lab4/` và sổ rủi ro `starter/docs/risk_register.csv`. Tiêu chí hoàn thành Lab 4 gồm: khắc phục V05 (`JdbcRepository`), V06 (template Thymeleaf), bổ sung tiêu đề bảo mật tại `SecurityConfig`, `Lab4InjectionH2Test` và `WebSecurityTest#v06*` đạt xanh, bằng chứng payload trước/sau, bảng triage V05–V06 và gắn tag `v2` trên `main`.

## 2. Xử lý SQLi và XSS

Nguyên nhân gốc của V05 và V06 cùng chung bản chất với nhóm lỗ hổng Lab 3: dữ liệu không tin cậy bị trình xử lý (JDBC `Statement`, Thymeleaf `th:utext`) hiểu nhầm thành cú pháp hoặc cấu trúc thay vì văn bản thường. SQLi còn nguy hiểm nhân đôi khi kết hợp với SHA-1 không muối (V07): payload UNION có thể dựng một dòng người dùng giả với vai trò `ADMIN` và mã băm do kẻ tấn công tự chọn.

- **Tham số hóa mọi truy vấn (V05):** `JdbcRepository.findUserByName` chuyển từ `Statement` ghép chuỗi sang `PreparedStatement` với tham số `?`. `JdbcRepository.history` tham số hóa `from_acc`, `to_acc`, từ khóa (`LIKE ? ESCAPE '\\'`), và cả `LIMIT ? OFFSET ?`. Hàm `escapeLike()` thoát `\` trước, sau đó mới thoát `%` và `_`, tránh thoát lặp; `Math.max(0, size)` và `Math.max(0, page)` chặn giá trị âm trước khi tính offset.
- **Mã hóa đầu ra theo ngữ cảnh (V06):** Đổi 8 vị trí từ `th:utext` sang `th:text` trong `dashboard.html`, `history.html`, `tx.html`, `admin.html`, `error.html`, để Thymeleaf mã hóa HTML khi hiển thị ghi chú, từ khóa tìm kiếm, biên nhận và dòng nhật ký. Rà soát toàn bộ `templates/` xác nhận không còn `th:utext`, `style=` hay `onclick=` nội tuyến; CSS chuyển hết ra tệp ngoài.
- **Tiêu đề bảo mật bổ sung:** Cấu hình tại `SecurityConfig.headers` đủ 4 tiêu đề: `Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `X-Frame-Options: DENY`. Vì không còn thuộc tính nội tuyến trong HTML, CSP không cần `unsafe-inline`.
- **Quyền tối thiểu, không lộ lỗi (Bước 2):** `JdbcRepository.DataAccessFailure` đã bọc `SQLException` bằng thông điệp cố định `"data access failure"`, không lộ nội dung `SQLException.getMessage()`. Tuy nhiên rà soát phát hiện `ErrorAdvice.java` (`@ExceptionHandler(Exception.class)`) vẫn gọi `e.printStackTrace()` và trả toàn bộ nội dung ra `${message}` của trang lỗi — đây là lỗ hổng V18 đã ghi nhận từ Lab 2, nằm ngoài phạm vi sửa bắt buộc của Lab 4 (thuộc test `WebSecurityTest.v18_errorsDoNotLeakInternals` ở Lab 5) nên **chưa được sửa trong v2**, chỉ ghi nhận lại.
- **Hạng mục giữ lại cho các Lab sau (ngoài phạm vi V05–V06):** phân quyền ở tầng service (V11), CSRF (V09), IDOR tại tầng web (V08), lộ chi tiết lỗi qua `ErrorAdvice` (V18) — đều đã có test sẵn trong `WebSecurityTest`/`Lab5AccessTest` nhưng thuộc phạm vi Lab 5.

## 3. Bảng triage V05–V06

| Mã / CWE | Tệp liên quan | Nguyên nhân gốc (v0) | Cách khắc phục (v2) | Kiểm thử xác nhận | Rủi ro | Trạng thái |
|---|---|---|---|---|---|---|
| **V05** (`CWE-89`) | `store/JdbcRepository.java` | `findUserByName` và `history` ghép chuỗi SQL trực tiếp; cho phép UNION dựng dòng người dùng giả, `OR 1=1` rò rỉ dữ liệu, stacked query (`; DROP TABLE txs; --`) xóa/sửa dữ liệu, `%`/`_` không thoát gây khớp sai. | Chuyển cả hai hàm sang `PreparedStatement`; `LIKE ? ESCAPE '\\'` với `escapeLike()`; tham số hóa `LIMIT ? OFFSET ?`; chặn `page`/`size` âm. | `Lab4InjectionH2Test` (6/6: 4 test gốc + `v05_groupPayloadStackedUpdateDoesNotRun`, `v05_groupPayloadsAreNeutralized` do nhóm bổ sung) | [điền mã R từ risk_register.csv] | Đã sửa (`v2`) |
| **V06** (`CWE-79`) | `templates/dashboard.html`, `history.html`, `tx.html`, `admin.html`, `error.html` | `th:utext` hiển thị dữ liệu người dùng (ghi chú, từ khóa, biên nhận, nhật ký) như HTML thật, cho phép XSS (`<script>`, `<img onerror>`, `<svg onload>`). | Đổi toàn bộ sang `th:text`; bỏ dựng HTML bằng nối chuỗi trong Java; bỏ `style=`/`onclick=` nội tuyến; thêm CSP không cần `unsafe-inline`. | `WebSecurityTest` (2/2: `v06_userContentIsHtmlEscaped` gốc + `v06_groupPayloadSvgOnloadIsEscaped` do nhóm bổ sung) | [điền mã R từ risk_register.csv] | Đã sửa (`v2`) |
| **V18** (`CWE-209`, ghi nhận lại) | `web/ErrorAdvice.java` | `e.printStackTrace()` đưa toàn bộ stack trace (gồm câu SQL thật trong `Caused by`) ra `${message}` của trang lỗi. | Chưa sửa trong Lab 4 (thuộc `WebSecurityTest.v18_errorsDoNotLeakInternals`, phạm vi Lab 5). | — | [R từ Lab 2] | Chưa sửa (Lab 5) |

## 4. Quy trình nhóm và review chéo

| Người thực hiện | Phạm vi | Ghi chú review |
|---|---|---|
| Chu Đức Châu Long Long (A) | `JdbcRepository.java`: `findUserByName` (PreparedStatement), `history` (tham số hóa + `escapeLike`). Rà soát 18 vị trí SQL trong file, xác nhận chỉ 2 hàm bị lỗi. | Phát hiện và ghi nhận trước: `ErrorAdvice.java` lộ stack trace qua `DataAccessFailure` (V18), giao cho C xử lý. |
| Đinh Trọng Hiệp (B) | `th:text` cho 8 template, bỏ style/onclick nội tuyến, cấu hình CSP và 3 tiêu đề còn lại tại `SecurityConfig.java`. | Tự review chéo bản V05 của A theo checklist 5 tiêu chí (template, inline style, nối chuỗi HTML, 4 tiêu đề, test xanh) trước khi bàn giao cho C. |
| Khổng Mai Linh (C) | Tích hợp bản vá A vào `main` (đã có sẵn Lab 3 + V06 của B); bổ sung 2 payload SQLi (`v05_groupPayloadStackedUpdateDoesNotRun`, `v05_groupPayloadsAreNeutralized`) và 1 payload XSS (`v06_groupPayloadSvgOnloadIsEscaped`); chạy kiểm thử hồi quy toàn bộ; bằng chứng payload tay. | Xác nhận không có xung đột giữa sửa đổi của A và B; chạy `mvn test` toàn bộ sau khi gộp để kiểm tra hồi quy. |

## 5. Kết quả kiểm thử trước và sau

- **Trước khi sửa (`before_test.txt`):** `Tests run: 5, Failures: 4, Errors: 1, Skipped: 0` — bao phủ cả `Lab4InjectionH2Test` (4 test gốc) và `WebSecurityTest.v06_userContentIsHtmlEscaped` (1 test), tất cả đỏ, khớp đúng bản chất lỗ hổng:
  - `v05_loginLookupIsParameterized`: `' OR '1'='1` khớp được (không nên khớp).
  - `v05_historySearchCannotLeakOtherUsersRows`: `' OR 1=1 --` rò rỉ dữ liệu tài khoản khác.
  - `v05_likeWildcardsAreLiteral`: `%` khớp 2 dòng thay vì 1 (chưa thoát ký tự đại diện).
  - `v05_stackedStatementsDoNotRun`: bảng `txs` bị xóa thật qua `'; DROP TABLE txs; --`.
  - `v06_userContentIsHtmlEscaped`: ghi chú không được mã hóa HTML.
- **Bằng chứng payload bổ sung của nhóm (`before_group_payloads.txt`):** chạy trên bản chưa sửa, 3 payload mới cũng đỏ như kỳ vọng — `v05_groupPayloadStackedUpdateDoesNotRun` cho thấy số tiền bị sửa từ `1000` thành `999999999` qua stacked `UPDATE`; `v05_groupPayloadsAreNeutralized` cho thấy payload dùng `/**/` thay dấu cách (`alice'/**/OR/**/'1'='1`) vẫn khớp được đăng nhập.
- **Sau khi sửa (`after_test.txt`):**
  - Lệnh: `mvn -q -Dtest='Lab4InjectionH2Test,WebSecurityTest#v06*' test`
  - Kết quả: **`Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`.**
- **Kiểm tra hồi quy toàn bộ dự án (`after_test_full.txt`):**
  - Lệnh: `mvn test`
  - Kết quả: `Tests run: 57, Failures: 33`. Toàn bộ lỗi còn lại thuộc `Lab5AccessTest`, `Lab6RaceTest`/`Lab6RaceH2Test`, `Lab7MoneyAndDataTest`, `Lab8PropertyTest`, `WebCookieTest`, và các phương thức `v08`/`v09`/`v11`/`v18` trong `WebSecurityTest` — đây là các lỗ hổng V07–V17 dành cho lab sau (có test sẵn trong mã nguồn nhưng chưa trong phạm vi sửa của Lab 4), không phải lỗi hồi quy do thay đổi V05/V06 gây ra. `ArchitectureRulesTest` (3/3), `Lab3InputTest` (4/4), `SmokeTest` (3/3) đều xanh, xác nhận không phá vỡ các lab trước.
- **Bằng chứng tay (payload UNION và XSS):**
  - [Điền: kết quả thử payload UNION (`x' UNION SELECT 1,'admin','7c4a8d09ca3762af61e59520943dc26494f8941b','ADMIN' --`) trên bản v0 và bản đã sửa, ảnh lưu tại `evidence/lab4/before_union.png` và `after_union.png`]
  - XSS: ghi chú `<img src=x onerror=alert(1)>` hiển thị biểu tượng ảnh vỡ trên bản v0 (`evidence/lab4/before_xss.png`); [điền kết quả ảnh "sau" xác nhận hiển thị nguyên văn `&lt;img...&gt;`]

*(Lưu ý định dạng: giữ nguyên quy ước UTF-8 không BOM cho các file bằng chứng mới, theo thống nhất từ Lab 3.)*

## 6. Cập nhật sổ rủi ro và trạng thái hoàn thành

Cập nhật cột `TrangThai` trong `docs/risk_register.csv`:

- **[mã R của V05], [mã R của V06]:** `Da sua (Lab 4, v2)`.
- **[mã R của V18 / ErrorAdvice]:** `Chua sua (Lab 5)` — đã xác nhận lại nguyên nhân trong Lab 4 nhưng để nguyên sửa ở Lab 5 theo đúng phạm vi đề.
- Các mục còn lại kế thừa trạng thái từ Lab 3 (`R01`–`R09`, `R11`–`R12`, `R14`–`R15`, `R17` vẫn `Chua sua (Lab sau)`).

Mã nguồn V05–V06, bằng chứng tại `evidence/lab4/`, báo cáo này, `design.md` (bổ sung ADR-004) và sổ rủi ro cập nhật cần được hoàn tất trên `main` và đánh dấu bằng tag **`v2`** trước khi nộp. Các bài kiểm thử Lab 5–8 (V07–V19) chưa nằm trong phạm vi bản `v2`.