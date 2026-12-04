# Tuần 9–10 — Hoàn thiện, phát hành, đo lường (đề tài B)

**Pha 6–7 (phát hành, vận hành) — v2.0.0-rc**
- Cấu hình an toàn mặc định cần đạt (`src/main/resources/application.properties`): bind `127.0.0.1`, H2 console tắt, `server.error.include-*=never`, cookie `HttpOnly`/`SameSite=Strict`/`Secure` (`MINIPAY_COOKIE_SECURE=true` sau HTTPS), mật khẩu admin và DB từ biến môi trường. Sửa nốt **V18** (H2 console, lộ lỗi).
- Chạy sau reverse proxy HTTPS (Nginx/Caddy); bật HSTS ở proxy.
- Docker: ảnh `eclipse-temurin:17-jre`, chạy bằng người dùng không phải root, hệ tệp chỉ đọc trừ `/data`.
- Giám sát: nhật ký kiểm toán (`/admin`), cảnh báo khi `login_failed` tăng đột biến hoặc nhiều `approve` Conflict; quy trình ứng phó (ai, làm gì trong 1 giờ đầu) trong `SECURITY.md`.
- Kiểm thử xâm nhập chéo giữa các nhóm theo thỏa thuận phạm vi bằng văn bản; mỗi phát hiện có mã, bước tái hiện, mức độ.

**Pha 8 (đo lường, báo cáo) — v2.0.0**
Chỉ số: số test (đỏ→xanh), cảnh báo SAST trước/sau, thời gian sửa trung bình theo lỗi, độ phủ, số lỗi tìm thấy ở pen-test chéo, số rủi ro Cao còn lại. Viết báo cáo theo `Mau_BaoCao_BTL` (Chương 13 hướng dẫn gốc), mục Kết quả dùng các bảng của các lab; mục Hạn chế nêu rõ những gì **chưa** được kiểm chứng.
