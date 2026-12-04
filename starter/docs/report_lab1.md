# Mục báo cáo Lab 1 — Chuẩn bị, Yêu cầu bảo mật và Đánh giá rủi ro (v0)

## 1. Bối cảnh và Tài sản
MiniPay là hệ thống ví điện tử nội bộ câu lạc bộ viết bằng Java 17 và Spring Boot `3.3.5`, hỗ trợ đồng thời giao diện Web (`web/`) và giao diện dòng lệnh (`cli/`) dùng chung lõi nghiệp vụ (`core/`, `service/`, `store/`).

Các tài sản trọng yếu cần bảo vệ gồm:
- **Số dư tài khoản** (Toàn vẹn: Rất cao, Sẵn sàng: Cao)
- **Sổ giao dịch** (Toàn vẹn: Rất cao, Bảo mật: Trung bình)
- **Thông tin xác thực / Mật khẩu** (Bảo mật & Toàn vẹn: Rất cao)
- **Nhật ký kiểm toán** (Toàn vẹn: Rất cao)
- **Hàng đợi giao dịch chờ duyệt `PENDING`** (Toàn vẹn: Cao)
- **Phiên đăng nhập & bí mật cấu hình** (Bảo mật & Toàn vẹn: Rất cao)
- **Tệp xuất sao kê & bản sao lưu** (Toàn vẹn: Cao)

Chi tiết tác nhân đe dọa và ma trận CIA xem tại [requirements.md](requirements.md).

## 2. Chuẩn lập trình và Yêu cầu bảo mật
- Bộ chuẩn lập trình an toàn cho MiniPay được thiết lập tại [SECURE_CODING.md](../SECURE_CODING.md), tham chiếu OWASP ASVS mức 1, CWE Top 25 và SEI CERT (STR31-C, FIO30-C, INT30–33-C, CON43-C/POS35-C, SER12-J/SER13-J cùng các quy tắc Java tương ứng).
- 15 yêu cầu bảo mật kiểm chứng được (**SR01–SR15**) và 12 kịch bản lạm dụng (**AC-01–AC-12**) phủ toàn bộ chức năng **FR01–FR08** được trình bày trong [requirements.md](requirements.md).

## 3. Tóm tắt Đánh giá rủi ro (RMF)
Tổng cộng **17 rủi ro (R01–R17)** đã được phân loại và xếp hạng theo $P \times T$ trong [risk_register.csv](risk_register.csv), bao phủ toàn bộ 19 khuyết tật cài sẵn **V01–V19**:
- **Mức Cao (10 rủi ro — R01–R10, gồm mọi rủi ro có $T = 3$):** chiếm quyền `admin` qua SQLi/SHA-1 (`V05, V07`), chi tiêu kép/TOCTOU (`V12`), vượt quyền `/admin` (`V11`), số âm/tràn số (`V14`), lặp yêu cầu/duyệt trùng (`V13`), mật khẩu mặc định/cookie/header (`V10`), RCE giải tuần tự hóa (`V16`), CSRF (`V09`), XSS (`V06`), path traversal (`V02`).
- **Mức Trung bình (7 rủi ro — R11–R17):** IDOR (`V08`), né phí salami (`V15`), giả mạo nhật ký (`V01`), CSV injection (`V17`), lộ H2 console/stack trace (`V18`), format string/thiếu kiểm tra tham số (`V03, V04`), thiếu quét CVE/SAST/độ phủ (`V19`).

## 4. Số đo Baseline (v0 — `mvn -q test`)
Kết quả chạy kiểm thử nền trên phiên bản `v0` (lưu chi tiết tại [baseline_tests.txt](../evidence/lab1/baseline_tests.txt)):
- **Tổng số test:** `53` · **Xanh:** `9` · **Đỏ:** `44` (`42 Failures`, `2 Errors`, `0 Skipped`).

| Lớp test | Tổng | Xanh | Đỏ (Failures + Errors) | Lab khắc phục |
|---|---:|---:|---:|---|
| `SmokeTest` | 3 | 3 | 0 | Lab 1 (nền) |
| `ArchitectureRulesTest` | 2 | 2 | 0 | Lab 2 |
| `Lab3InputTest` | 4 | 0 | 4 (3F + 1E) | Lab 3 |
| `Lab4InjectionH2Test` | 4 | 0 | 4 (3F + 1E) | Lab 4 |
| `Lab5AccessTest` | 6 | 0 | 6 (6F) | Lab 5 |
| `Lab6RaceTest` | 6 | 2 | 4 (4F) | Lab 6 |
| `Lab6RaceH2Test` | 6 | 1 | 5 (5F) | Lab 6 |
| `Lab7MoneyAndDataTest` | 10 | 1 | 9 (9F) | Lab 7 |
| `Lab8PropertyTest` | 5 | 0 | 5 (5F) | Lab 8 |
| `WebCookieTest` | 1 | 0 | 1 (1F) | Lab 5 |
| `WebSecurityTest` | 6 | 0 | 6 (6F) | Lab 4, 5, 9 |
| **Tổng cộng** | **53** | **9** | **44 (42F + 2E)** | — |
