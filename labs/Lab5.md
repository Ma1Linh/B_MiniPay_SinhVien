# Lab 5 — Xác thực, phiên và phân quyền (Tuần 5) · phiên bản đạt: v3

**Sửa:** V07, V08, V09, V10 (phần mặc định/cookie), V11. **Test cần xanh:** `Lab5AccessTest` (6), `WebSecurityTest` (v09, v11, v08, v10), `WebCookieTest`.

## Bước 1. Băm mật khẩu và chính sách (V07)
`PasswordHasher`: **PBKDF2-HMAC-SHA256**, muối ngẫu nhiên 16 byte, ≥210.000 vòng (OWASP), định dạng `pbkdf2$iter$salt$hash`, so sánh `MessageDigest.isEqual`, giới hạn độ dài mật khẩu ≤128 (chống DoS băm). `Validators.password`: 10–128 ký tự, khác tên đăng nhập. `AuthService`: khóa tạm 5 phút sau 5 lần sai (đúng mật khẩu vẫn bị khóa trong thời gian khóa), thông báo lỗi **chung** (`bad credentials`) và luôn băm một lần dù không có user (cân bằng thời gian). Tên `admin`, `club` đã dành riêng.
> Sau SQLi (Lab 4) đã chặn, hash yếu vẫn là rủi ro khi lộ CSDL — sửa cả hai.

## Bước 2. Phiên và cấu hình bí mật (V10)
`application.properties`: `server.servlet.session.cookie.http-only=true`, `same-site=strict`, `secure=true` khi sau HTTPS, `timeout=15m`; `sessionFixation().migrateSession()`; đăng xuất hủy phiên và xóa cookie. **Không có mật khẩu admin mặc định**: lấy từ `MINIPAY_ADMIN_PASSWORD`, nếu trống thì sinh ngẫu nhiên và in một lần (`Bootstrap.seed`). Không đưa bí mật vào Git.

## Bước 3. CSRF (V09)
Bỏ `csrf().disable()`. Mọi `<form method=post th:action=...>` Thymeleaf tự thêm token. Test: POST không token → 403, có `csrf()` → 3xx. Khuyến nghị: dạng form đa phần (`multipart`) cần token trên URL — nên tránh tải lên tệp ở các màn đổi trạng thái (xem `/admin/restore` dùng ô văn bản).

## Bước 4. Kiểm soát truy cập tập trung (V08, V11)
Hai lớp, **cả hai** cần có:
1. Bộ lọc: `.requestMatchers("/admin/**").hasRole("ADMIN")`, `.anyRequest().authenticated()`.
2. Lớp dịch vụ: `requireMember/requireAdmin`; `getTx` chỉ cho hai bên (hoặc quản trị với giao dịch chờ duyệt) và trả `NotFound` (không phải `Forbidden`) để không lộ sự tồn tại của `id`; `approve/reject` cấm duyệt giao dịch của chính mình (bốn mắt).
Sinh test phân quyền từ ma trận quyền ở Hướng dẫn chung §1.

## Kiểm thử và công cụ
```bash
mvn -q -Dtest='Lab5AccessTest,WebSecurityTest,WebCookieTest' test
```
Tay: đăng nhập `alice`, mở `/tx/<id của bob>`; gọi `POST /admin/approve/1` bằng `curl` khi chưa có token.

## Lỗi thường gặp
Chỉ ẩn nút "Quản trị" trên giao diện; kiểm quyền ở controller nhưng quên ở CLI/dịch vụ; trả 403 cho đối tượng của người khác (lộ `id` hợp lệ); lockout tính theo IP khiến khóa nhầm người khác (ở đây theo tên đăng nhập, cân nhắc đánh đổi: kẻ tấn công có thể khóa nạn nhân — ghi vào ARA).

## Sản phẩm nộp
Code đã sửa, test xanh, bảng triage V07–V11, ma trận quyền kèm test, tag `v3`. **Mục báo cáo:** Xác thực, phiên, phân quyền.
