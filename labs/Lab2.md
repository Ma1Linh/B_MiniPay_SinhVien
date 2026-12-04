# Lab 2 — Thiết kế an toàn và mô hình hóa mối đe dọa (Tuần 2, Pha 2) · phiên bản đạt: v0 (đã tái cấu trúc)

**Mục tiêu.** Áp dụng nguyên tắc Saltzer–Schroeder, giảm bề mặt tấn công, vẽ DFD với ranh giới tin cậy, STRIDE, ARA, ghi ADR. Mã v0 **đã tách module**; nhiệm vụ là *chứng minh* kiến trúc đúng và ghi lại.

## Bước 1. Saltzer–Schroeder áp vào MiniPay
Điền bảng: *mặc định từ chối* (đường dẫn web mặc định cần đăng nhập), *quyền tối thiểu* (tài khoản CSDL, vai trò), *điều hòa hoàn toàn* (kiểm quyền ở **lớp dịch vụ**, không chỉ ở web), *phân tách đặc quyền* (bốn mắt khi duyệt), *cơ chế kinh tế* (lõi nhỏ, ít phụ thuộc), *thiết kế mở* (không giấu bí mật trong mã), *chấp nhận tâm lý* (thông báo lỗi rõ ràng nhưng không lộ nội bộ).

## Bước 2. Giảm bề mặt tấn công
Liệt kê điểm vào: biểu mẫu (đăng ký, nạp, chuyển, tìm), tham số URL (`id`, `q`, `page`), tệp (sao lưu, tên tệp xuất), `H2 console`, cổng mạng. Đánh dấu cái nào **loại bỏ** được (H2 console, bind `0.0.0.0`).

## Bước 3. Kiểm tra kiến trúc bằng test
Chạy `ArchitectureRulesTest` (xanh ở v0). Thêm một quy tắc của nhóm (ví dụ: chỉ `store` được dùng `java.sql`).

## Bước 4. DFD và ranh giới tin cậy
Vẽ DFD mức 1 (Mermaid trong `docs/design.md`). Tối thiểu: Thành viên/Quản trị → [TB1] → Web/CLI → Dịch vụ → [TB2] → CSDL H2, hàng đợi duyệt, tệp xuất/sao lưu. Đánh dấu dữ liệu không tin cậy đi qua TB1 và tệp sao lưu đi vào TB2.

## Bước 5. STRIDE
Với mỗi luồng/kho, điền S-T-R-I-D-E. Ví dụ: *Spoofing*: giả mạo phiên (V10); *Tampering*: sửa `id` trong URL, số âm (V08, V14); *Repudiation*: giả mạo dòng log (V01); *Information disclosure*: lỗi chi tiết (V18), IDOR; *DoS*: `size` rất lớn (V04), regex/khóa; *Elevation*: truy cập `/admin` (V11).

## Bước 6. ARA (phân tích rủi ro kiến trúc)
Ít nhất 5 mục: điểm lỗi đơn (hàng nóng tài khoản `club`), phụ thuộc H2 tệp, quyền quản trị quá rộng, hàng đợi duyệt (TOCTOU), sao lưu.

## Bước 7. ADR
Ghi tối thiểu 3 quyết định: (1) tiền là `long` đồng, không `double`; (2) lõi không phụ thuộc Spring để dùng chung CLI/web; (3) bảo mật nhiều lớp: bộ lọc web + dịch vụ + ràng buộc CSDL.

## Sản phẩm nộp
`docs/design.md` (DFD, STRIDE, ARA, ADR), kết quả `ArchitectureRulesTest`, cập nhật `risk_register.csv`. **Mục báo cáo:** Thiết kế và mô hình đe dọa.
