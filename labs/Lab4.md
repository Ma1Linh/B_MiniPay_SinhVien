# Lab 4 — SQL injection và XSS (Tuần 4) · phiên bản đạt: v2

**Sửa:** V05 (SQLi), V06 (XSS). **Test cần xanh:** `Lab4InjectionH2Test` (4 test, cần H2 — Maven), `WebSecurityTest.v06_userContentIsHtmlEscaped`.

## Bối cảnh
`JdbcRepository.findUserByName` và `history` ghép chuỗi SQL. Vì mật khẩu được kiểm tra ở mã Java *sau* khi tra người dùng, kẻ tấn công dùng **UNION** để "bịa" một dòng người dùng:
```
username:  x' UNION SELECT 1,'admin','<sha1 cua mat khau ke tan cong biet>','ADMIN' --
```
→ CSDL trả về dòng giả (vai trò ADMIN, hash do kẻ tấn công chọn) → đăng nhập quản trị. Đây là lý do SQLi + băm yếu (V07) nguy hiểm nhân đôi. Chỉ thử trên máy của nhóm.

## Bước 1. Tham số hóa mọi truy vấn (V05)
```java
// Không an toàn
st.executeQuery("SELECT ... WHERE name = '" + name + "'");
// An toàn
try (PreparedStatement p = c.prepareStatement("SELECT id, name, pw, role FROM users WHERE name = ?")) { p.setString(1, name); ... }
```
Với `LIKE`: thoát `\`, `%`, `_` trong từ khóa và dùng `ESCAPE '\'` để `%` chỉ khớp ký tự `%` thật. `LIMIT ? OFFSET ?` cũng tham số hóa. Khi phải tạo số dấu `?` động (`IN (?,?,?)`), chỉ ghép dấu `?`, không ghép dữ liệu.

## Bước 2. Quyền tối thiểu, không lộ lỗi
Tài khoản CSDL của ứng dụng không cần DDL sau khi khởi tạo (ghi vào ADR); `DataAccessFailure` bọc `SQLException`, **không** đưa thông điệp SQL ra người dùng.

## Bước 3. Mã hóa đầu ra theo ngữ cảnh (V06)
Thymeleaf: **`th:text`** (mã hóa HTML) thay `th:utext` ở mọi chỗ hiển thị ghi chú, từ khóa, biên nhận, nhật ký. Không dựng HTML bằng nối chuỗi trong Java. Biên nhận có `<` vẫn phải thành `&lt;`.

## Bước 4. Tiêu đề bổ sung
CSP `default-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `X-Frame-Options: DENY` (cấu hình ở `SecurityConfig.headers`; kiểm bằng `WebSecurityTest.v10_*`). Không dùng `style=`/`onclick=` nội tuyến để CSP không cần `unsafe-inline`.

## Kiểm thử và công cụ
```bash
mvn -q -Dtest='Lab4InjectionH2Test,WebSecurityTest#v06*' test
```
Thêm payload của nhóm vào test (ví dụ `'; DROP TABLE txs; --`, `%' OR '1'='1`, `<img src=x onerror=...>`). Tay: dùng payload UNION ở trên vào form đăng nhập của bản v0 (trước khi sửa) rồi của bản đã sửa của nhóm, chụp màn hình trước/sau.

## Lỗi thường gặp
Tham số hóa giá trị nhưng quên `ORDER BY`/`LIMIT` (ghép chuỗi); thoát nháy đơn thủ công; `th:utext` "vì cần in đậm"; chỉ mã hóa ở một trang.

## Sản phẩm nộp
`JdbcRepository` an toàn, mẫu dùng `th:text`, CSP; test xanh; bằng chứng payload trước/sau; triage V05–V06; tag `v2`. **Mục báo cáo:** SQLi và XSS.
