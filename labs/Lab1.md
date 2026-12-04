# Lab 1 — Chuẩn bị, yêu cầu bảo mật và đánh giá rủi ro (Tuần 1, Pha 0–1) · phiên bản đạt: v0

**Mục tiêu.** Dựng nền (repo, CI, chuẩn lập trình), chạy được v0, xác định cần bảo vệ gì, khỏi ai, mức nghiêm trọng. Lab này **chưa sửa lỗi nào**.

## Bước 1. Repo, chạy v0, CI cơ bản
```bash
cd starter
mvn -q test                       # SmokeTest xanh, các test khác ĐỎ (đó là baseline)
mvn spring-boot:run               # http://localhost:8080 ; CLI: ../scripts/run-cli.sh starter
git init && git add . && git commit -m "lab1: baseline v0" && git tag v0
```
Lưu danh sách test đỏ vào `evidence/lab1/baseline_tests.txt` (đây là số đo "trước"). CI tối thiểu: `mvn -B test` mỗi PR (`.github/workflows/ci.yml`).

## Bước 2. Chuẩn lập trình an toàn (`SECURE_CODING.md`)
Tham chiếu OWASP ASVS mức 1, CWE Top 25, CERT Java. Điền bảng:

| Quy tắc gốc | Ý nghĩa | Tương đương trong MiniPay |
|---|---|---|
| STR31-C | Đủ chỗ, giới hạn chuỗi | Độ dài tên/ghi chú/từ khóa/kích thước thân yêu cầu |
| FIO30-C | Không đưa dữ liệu người dùng vào chuỗi định dạng | Không `String.format(template_nguoi_dung, ...)` |
| INT30–33-C | Số nguyên an toàn | `Math.addExact`, kiểm miền, không `double` cho tiền |
| CON43-C, POS35-C | Tránh tranh chấp | Giao dịch CSDL, khóa hàng, `UPDATE ... WHERE` có điều kiện |
| SER12-J, SER13-J | Không giải tuần tự hóa dữ liệu không tin cậy | Định dạng văn bản thuần; `ObjectInputFilter` |

## Bước 3. Tài sản và mục tiêu CIA
Mẫu (mở rộng thêm): **Số dư** C: Trung bình · I: **Rất cao** · A: Cao; **Sổ giao dịch** I: Rất cao; **Mật khẩu** C: Rất cao; **Nhật ký kiểm toán** I: Rất cao; **Hàng đợi duyệt** I: Cao. Tác nhân: thành viên tò mò, thành viên gian lận, tài khoản bị chiếm, kẻ tấn công từ mạng, quản trị lạm quyền.

## Bước 4. Yêu cầu bảo mật (câu kiểm chứng được)
| Mã | Yêu cầu | Kiểm chứng |
|---|---|---|
| SR01 | Mật khẩu PHẢI lưu bằng hàm băm chậm có muối | `Lab5AccessTest.v07_*` |
| SR02 | Giao dịch CHỈ hai bên (và quản trị với giao dịch chờ duyệt) được xem | `v08_*` |
| SR03 | Mọi truy vấn CSDL PHẢI tham số hóa | `Lab4InjectionH2Test`, SpotBugs |
| SR04 | Số dư KHÔNG BAO GIỜ âm; tổng tiền được bảo toàn | `Lab6RaceTest`, `Lab8PropertyTest` |
| SR05 | Số tiền PHẢI là số nguyên trong [1, 10^12] | `Lab7MoneyAndDataTest.v14_*` |
| SR06 | Mọi POST đổi trạng thái PHẢI có bảo vệ CSRF | `WebSecurityTest.v09_*` |
| SR07 | Nạp, chuyển, duyệt, đăng nhập PHẢI ghi nhật ký kiểm toán không giả mạo được | `Lab3InputTest.v01_*` |
| SR08 | Cùng một yêu cầu gửi lại KHÔNG được tạo giao dịch thứ hai | `v13_*` |

## Bước 5. Abuse case (≥ 1 cho mỗi use case chính)
Mẫu **AC-01 (rút trùng)** — *Ai:* thành viên gian lận. *Mục đích:* tiêu quá số dư. *Các bước:* gửi 20 yêu cầu chuyển tiền cùng lúc từ tài khoản có số dư đủ cho 9 lệnh. *Hậu quả:* mất tiền của câu lạc bộ. *Biện pháp:* khóa hàng + giao dịch (SR04, Lab 6).
Viết thêm: AC-02 chuyển số âm để "kéo" tiền người khác; AC-03 đọc biên nhận người khác bằng đổi `id`; AC-04 tải lên bản sao lưu độc hại; AC-05 chia nhỏ giao dịch 199 đồng để né phí; AC-06 chèn dòng giả vào nhật ký.

## Bước 6. Rủi ro theo RMF
Chấm $P, T \in \{1,2,3\}$, xếp theo $P\times T$; mọi rủi ro có $T=3$ vào nhóm **Cao**. Mẫu `risk_register.csv`: `R01, Chiếm tài khoản admin qua SQLi/UNION và SHA-1 (V05,V07), P=3, T=3, Cao, Lab 4–5`. Lập **ít nhất 12 dòng** phủ V01–V19.

## Sản phẩm nộp
`SECURE_CODING.md`, `docs/requirements.md` (SR + abuse case), `docs/risk_register.csv`, `evidence/lab1/baseline_tests.txt`, tag `v0`. **Mục báo cáo:** Bối cảnh, tài sản, yêu cầu, bảng rủi ro, số đo baseline (số test đỏ theo lab).
