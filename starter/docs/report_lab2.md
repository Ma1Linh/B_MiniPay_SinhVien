# BÁO CÁO LAB 2 — THIẾT KẾ AN TOÀN VÀ MÔ HÌNH HÓA MỐI ĐE DỌA

- **Học phần:** Kỹ thuật lập trình an toàn (`CSE703153`)
- **Đề tài:** MiniPay — Java 17 / Spring Boot `3.3.5`
- **Phiên bản phân tích:** v0 (mã nguồn có chủ đích chứa lỗi)
- **Ngày tổng hợp:** 2026-12-16

## 1. Phạm vi và nguồn dữ liệu

Đối chiếu yêu cầu trong `labs/Lab2.md`, mã nguồn và test trong `starter/`, bảng `Lab2_B.xlsx` của A, tài liệu bàn giao `Ban_Giao_Lab2_Nguoi_B.docx` của B, cùng các sản phẩm Lab 2 đã có trong repo. Nội dung phân biệt thiết kế mục tiêu với trạng thái v0; không coi đề xuất khắc phục là đã triển khai.

## 2. Quy trình nhóm và kết quả theo giai đoạn

| Giai đoạn | Thành viên A | Thành viên B | Thành viên C / tổng hợp |
|---|---|---|---|
| Ngày 1 | Hoàn thành Bước 1–2 trong workbook: Saltzer–Schroeder và bề mặt tấn công. | Hoàn thành Bước 4: DFD mức 1, luồng F1–F8 và ranh giới TB1/TB2 trong tài liệu bàn giao. | Hoàn thành ADR Bước 7 trong `docs/design.md`. |
| Ngày 2 | Bước 3 theo phân công; workbook không kèm minh chứng chạy test hoặc quy tắc mới. Người tổng hợp hoàn tất phần còn thiếu bằng test cô lập Java serialization. | Hoàn thành Bước 5: bảng STRIDE theo luồng/kho dữ liệu. | Hoàn thành ARA Bước 6 với 5 rủi ro kiến trúc. |
| Ngày 3 | Không có tệp review riêng của A về STRIDE trong dữ liệu bàn giao. | Đã xem chéo bảng A; đề xuất bổ sung CLI vào bề mặt tấn công và `AuthService`/`PasswordHasher` vào bằng chứng thiết kế mở. | Đã áp dụng góp ý B; thực hiện review kỹ thuật độc lập cho STRIDE, gộp các rủi ro trùng vào `risk_register.csv`, hoàn tất báo cáo. Review STRIDE này được ghi là của người tổng hợp, không quy cho A. |

## 3. Thiết kế và mô hình đe dọa

| Sản phẩm | Nội dung hoàn thành | Vị trí |
|---|---|---|
| Saltzer–Schroeder | Đối chiếu đủ 7 nguyên tắc với cấu hình và lớp thực tế; đánh dấu chính xác các khoảng trống như H2 console công khai, DB `sa` không mật khẩu, kiểm quyền dịch vụ, bốn mắt, SHA-1 và lộ lỗi. | [design.md](design.md), mục 1 |
| Attack surface | Ghi nhận biểu mẫu, URL (`id`, `q`, `page`, `size`), tệp, H2 console, bind `0.0.0.0`, cổng web và CLI. CLI được bổ sung theo review của B. | [design.md](design.md), mục 2 |
| DFD | Ghi các luồng F1–F8, dữ liệu không tin cậy qua TB1 và ranh giới lưu trữ TB2; hàng đợi `PENDING` được thể hiện là các dòng Tx trong H2. Chú thích rằng restore v0 hiện chỉ đọc/đếm bản ghi, chưa ghi lại DB. | [design.md](design.md), mục 3 |
| STRIDE | Bao phủ S-T-R-I-D-E trên luồng người dùng, lời gọi service, H2/hàng đợi và file; review lại phân loại IDOR, thông tin DB, regex/khóa đăng nhập và backup theo mã nguồn. | [design.md](design.md), mục 4 |
| ARA | Phân tích 5 rủi ro theo yêu cầu: tài khoản nóng `club`, H2 file, quyền ADMIN rộng, TOCTOU khi duyệt, serialization trong backup. | [design.md](design.md), mục 5 |
| ADR | Chốt 3 quyết định: tiền là `long` đồng; lõi không phụ thuộc Spring; bảo mật nhiều lớp ở Web/service/DB. | [design.md](design.md), mục 6 |

## 4. Quy tắc kiến trúc và kết quả kiểm thử

Mã đã có hai kiểm tra: lõi không phụ thuộc Spring/Web và JDBC chỉ ở `store` (ngoại lệ kiểu `SQLException`). Đã thêm quy tắc nhóm: API Java serialization (`ObjectInputStream`, `ObjectOutputStream`, `Serializable`) chỉ xuất hiện trong `BackupService`, giúp cô lập đường thay thế định dạng backup.

Lệnh chạy trong `starter/`:

```text
mvn -q -Dtest=ArchitectureRulesTest test
```

**Kết quả: PASS, 3 test, 0 failure, 0 error, 0 skipped.** Kết quả được lưu tại [architecture_rules.txt](../evidence/lab2/architecture_rules.txt) và Maven Surefire report. Quy tắc mới chỉ cô lập API tuần tự hóa; nó không làm cho `BackupService` v0 an toàn. Lỗi deserialization V16 vẫn là rủi ro và được phản ánh trong ARA-05.

## 5. Gộp risk register và review chéo

Giữ các mục rủi ro hiện hữu R01–R18, bổ sung cột `STRIDERefs` để liên kết các đề xuất R-STRIDE-01–05 với rủi ro tương ứng, không tạo dòng trùng. Cột `ARA` tiếp tục liên kết năm rủi ro kiến trúc. Sổ hiện có 18 mục, bao phủ V01–V19 và rủi ro lưu trữ H2.

| Đề xuất từ bảng STRIDE của B | Mục risk register đã gộp |
|---|---|
| R-STRIDE-01, spoofing / lộ thông tin xác thực H2 | R06, R15, R18 |
| R-STRIDE-02, leo thang quyền admin | R03 |
| R-STRIDE-03, tampering / IDOR / số tiền sai / bốn mắt | R03, R04, R05, R11 |
| R-STRIDE-04, lộ thông tin / chối bỏ | R11, R13, R15 |
| R-STRIDE-05, tampering backup / path traversal | R07, R10 |

Review B đối với workbook A đã được áp dụng: thêm CLI vào attack surface, sửa bằng chứng thiết kế mở để dẫn `AuthService` và `PasswordHasher`, và phản ánh việc v0 dùng SHA-1 không muối cùng mật khẩu mặc định khi thiếu biến môi trường. Review STRIDE ở ngày 3 do tài liệu A không có phản hồi riêng; báo cáo ghi rõ đây là review của người tổng hợp.

## 6. Trạng thái hoàn thành

Các sản phẩm Lab 2 gồm `docs/design.md`, kết quả `ArchitectureRulesTest`, `docs/risk_register.csv` và báo cáo đã được hoàn thiện. Kiểm thử xác nhận các quy tắc kiến trúc hiện tại chạy xanh; đánh giá không khẳng định các lỗ hổng v0 đã được sửa. Những việc khắc phục như tắt H2 console, role check ở service, giao dịch nguyên tử và thay backup serialization vẫn là khuyến nghị cho các lab sau.
