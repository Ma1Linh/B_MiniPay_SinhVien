# Đề tài B — MiniPay (Java 17, Spring Boot) · Hướng dẫn chung

Học phần **Kỹ thuật lập trình an toàn (CSE703153)** · Phenikaa School of Computing.
Tài liệu này thay các Chương 3–4 của bản hướng dẫn SafeSubmit khi nhóm chọn **đề tài B**. Khung 8 lab, thang chấm, quy tắc Git và cấu trúc báo cáo giữ nguyên như `00_HuongDan_Chung`.

## 1. Bối cảnh và yêu cầu chức năng
MiniPay là ví điện tử nội bộ của một câu lạc bộ. Ba vai trò: **MEMBER** (thành viên), **ADMIN** (quản trị), **SYSTEM** (tài khoản `club` thu phí, không đăng nhập). Tiền tính bằng đồng (VND), số nguyên.

| Mã | Chức năng | Vai trò |
|---|---|---|
| FR01 | Đăng ký, đăng nhập, đăng xuất | Mọi người dùng |
| FR02 | Nạp tiền (tối đa 20.000.000 đồng mỗi lần) | Thành viên |
| FR03 | Chuyển tiền cho thành viên khác; phí 0,5% (tối thiểu 1 đồng) | Thành viên |
| FR04 | Giao dịch từ 5.000.000 đồng chờ quản trị duyệt (tiền người gửi bị giữ lại) | Thành viên, Quản trị |
| FR05 | Xem số dư, lịch sử, tìm theo ghi chú, xem biên nhận (mẫu do người dùng đặt) | Thành viên |
| FR06 | Xuất sao kê CSV (tải về hoặc ghi tệp ở CLI) | Thành viên |
| FR07 | Duyệt/từ chối giao dịch lớn, xem nhật ký kiểm toán, danh sách thành viên | Quản trị |
| FR08 | Sao lưu và kiểm tra bản sao lưu giao dịch | Quản trị |

### Ma trận quyền (đích cần đạt ở v3)
| Thao tác | Thành viên | Quản trị |
|---|---|---|
| Nạp, chuyển tiền | có | không |
| Xem giao dịch | của mình (là bên gửi hoặc nhận) | chỉ giao dịch đang chờ duyệt |
| Duyệt/từ chối | không | có, **không** được duyệt giao dịch của chính mình (bốn mắt) |
| Nhật ký, danh sách thành viên, sao lưu | không | có |

## 2. Kiến trúc
```
Trình duyệt ──HTTP──▶ web (Spring MVC, Security, Thymeleaf)  ┐
Terminal   ──stdin──▶ cli (MiniPayCli)                        ├─▶ service (Auth, Ledger, Export, Backup)
                                                              ┘        │
                                       core (Money, Validators, ...)   ▼
                                                              store (Repository: InMemory | JDBC/H2)
```
Quy tắc kiến trúc (có test `ArchitectureRulesTest`): `model`, `core`, `store`, `service`, `cli` **không** phụ thuộc Spring hay `web`. Nhờ đó cùng một lõi phục vụ cả **GUI web** lẫn **CLI**.

## 3. Cấu trúc kho mã
```
starter/    # v0: có 19 khuyết tật cài sẵn + toàn bộ test (nhiều test đang ĐỎ) — nhóm làm từ đây
  docs/     # nhóm tự viết: requirements.md, design.md, risk_register.csv, triage.csv...
  evidence/ # bằng chứng trước/sau theo lab: evidence/lab1 ... lab8
labs/       # đề các lab (tệp này và Lab1..Lab8, Lab9_HoanThien)
scripts/    # chạy CLI/web/test, biên dịch lõi không cần Maven
```

## 4. Danh mục khuyết tật cài sẵn (v0)
| Mã | Mô tả | CWE | Nơi | Lab |
|---|---|---|---|---|
| V01 | Ghi nhật ký nguyên văn dữ liệu người dùng (giả mạo dòng log) | 117 | `SafeLog` | 3 |
| V02 | Tên tệp xuất sao kê ghép vào đường dẫn, thoát thư mục, ghi đè | 22 | `ExportService` | 3 |
| V03 | Mẫu biên nhận người dùng nhập dùng làm chuỗi định dạng `String.format` | 134 | `ReceiptTemplate` | 3 |
| V04 | Không chuẩn hóa/kiểm tra: phân trang, từ khóa, tên, ghi chú, mã yêu cầu | 20, 400 | `Validators` | 3 |
| V05 | SQL injection ở tra cứu người dùng và tìm lịch sử | 89 | `JdbcRepository` | 4 |
| V06 | XSS lưu trữ/phản chiếu: `th:utext` với ghi chú, từ khóa, biên nhận | 79 | `templates/*.html` | 4 |
| V07 | Mật khẩu SHA-1 không muối; không chính sách; không khóa tạm; lộ "user không tồn tại" | 916, 328, 307, 204 | `PasswordHasher`, `AuthService` | 5 |
| V08 | IDOR: xem giao dịch/biên nhận của người khác theo `id` | 639 | `LedgerService.getTx` | 5 |
| V09 | Tắt CSRF | 352 | `SecurityConfig` | 5 |
| V10 | Admin mặc định `admin123`; cookie phiên thiếu cờ; không tiêu đề bảo vệ; nghe mọi giao diện | 798, 614, 1004, 693 | `Bootstrap`, `application.properties` | 5, 9 |
| V11 | Thiếu kiểm tra vai trò ở `/admin/**` và ở lớp dịch vụ | 862, 863 | `SecurityConfig`, `LedgerService` | 5 |
| V12 | Kiểm tra số dư rồi mới trừ (chi tiêu kép, mất cập nhật); không khóa hàng; không CHECK số dư ≥ 0 | 362, 367 | `LedgerService`, `JdbcRepository` | 6 |
| V13 | Không idempotent (bấm hai lần/phát lại); duyệt một giao dịch hai lần | 362, 799 | `LedgerService` | 6 |
| V14 | Số tiền âm/0/NaN-kiểu/quá lớn; tràn số `long` | 20, 190, 1284 | `Money` | 7 |
| V15 | Phí bằng `double` rồi cắt cụt: giao dịch dưới 200 đồng miễn phí (salami) | 1339, 682 | `Money.fee` | 7 |
| V16 | Nhập bản sao lưu bằng `ObjectInputStream.readObject` | 502 | `BackupService` | 7 |
| V17 | CSV injection ở sao kê | 1236 | `Csv` | 7 |
| V18 | H2 console mở, lộ stack trace và thông điệp lỗi | 489, 209 | `application.properties`, `ErrorAdvice` | 9 |
| V19 | Không quét phụ thuộc, không SAST, không đo độ phủ, không cổng CI | 1104 | `pom.xml`, CI | 7, 8 |

> Mã nguồn `starter/` chứa lỗi cố ý, **không triển khai ra mạng**. Mọi thử tấn công chỉ trên máy của nhóm.

## 5. Chạy chương trình
**Yêu cầu:** JDK 17+, Maven 3.9+ (để chạy web và test). CLI lõi chạy được chỉ với JDK.

```bash
# GUI web (http://127.0.0.1:8080) — ở v0 tài khoản admin/admin123 (V10)
cd starter && mvn spring-boot:run
# Sau khi sửa V10 (Lab 5), mật khẩu admin lấy từ biến môi trường:
#   MINIPAY_ADMIN_PASSWORD='mat-khau-admin-dai' mvn spring-boot:run
# Tests
mvn test
# CLI (không cần Maven): biên dịch lõi + CLI rồi chạy (kho trong bộ nhớ, hoặc H2 nếu có trên classpath)
../scripts/run-cli.sh starter
```
Ví dụ phiên CLI:
```
guest> register alice          (nhập mật khẩu ở dòng kế)
guest> login alice
alice> deposit 1000000
alice> transfer bob 100000 tien an trua
alice> history
alice> export thang-11
```

## 6. Ánh xạ lab → khuyết tật → test cần xanh
| Lab | Chủ đề | Sửa | Test (thư mục `src/test/java`) |
|---|---|---|---|
| 1 | Yêu cầu, rủi ro, baseline | — | `SmokeTest` (xanh ngay ở v0) |
| 2 | Thiết kế, DFD, STRIDE | — (tài liệu + quy tắc kiến trúc) | `ArchitectureRulesTest` |
| 3 | Đầu vào, chuỗi, đường dẫn, log | V01–V04 | `Lab3InputTest` |
| 4 | SQLi, XSS | V05, V06 | `Lab4InjectionH2Test`, `WebSecurityTest.v06` |
| 5 | Xác thực, phiên, phân quyền | V07–V11 | `Lab5AccessTest`, `WebSecurityTest`, `WebCookieTest` |
| 6 | Tranh chấp, toàn vẹn số tiền | V12, V13 | `Lab6RaceTest`, `Lab6RaceH2Test` |
| 7 | Miền giá trị, tiền, tuần tự hóa, CSV, phụ thuộc | V14–V17, V19 | `Lab7MoneyAndDataTest` |
| 8 | SAST, thuộc tính/fuzz, DAST, CI | V19 | `Lab8PropertyTest` + SpotBugs/CI |

Mỗi lab kết thúc bằng: chạy toàn bộ test, chạy phân tích tĩnh, ghi bảng triage, gắn tag `vK`, lưu bằng chứng trước/sau vào `evidence/labN/`.

## 7. Đánh giá
Giữ nguyên thang 6 điểm/lab: sửa đúng gốc (2) · bằng chứng trước/sau (2) · test hồi quy thất bại khi đưa lỗi cũ trở lại (1) · tài liệu, triage, mục báo cáo (1).

## Môi trường Windows (v2.0.0)
Sinh viên dùng Windows làm theo `WINDOWS.md` ở thư mục gốc. Đối chiếu lệnh trong các lab:

| Lệnh trong lab (bash) | Windows (PowerShell) |
|---|---|
| `scripts/run-cli.sh starter` | `.\scripts\run-cli.ps1 starter` |
| `cd starter && mvn test` | `.\scripts\test.ps1 starter` |
| `mvn verify` (sau khi thêm SpotBugs/JaCoCo ở Lab 7–8) | `.\scripts\test.ps1 starter -Verify` |
| `MINIPAY_ADMIN_PASSWORD=... mvn spring-boot:run` | `.\scripts\run-web.ps1 starter -AdminPassword '...'` |
| `H2_JAR=... scripts/run-cli.sh starter --store h2` | `$env:H2_JAR = '...'; .\scripts\run-cli.ps1 starter --store h2` |
