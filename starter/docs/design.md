# Lab 2 — Thiết kế an toàn và mô hình hóa mối đe dọa

**Phạm vi:** kiến trúc MiniPay v0 trong mã nguồn hiện tại. Các điểm ghi là “thiết kế mục tiêu” chưa được coi là đã triển khai nếu mã v0 chưa có kiểm soát tương ứng. Yêu cầu nghiệp vụ và mã lỗi tham chiếu tại [requirements.md](requirements.md).

## 1. Kiến trúc và nguyên tắc thiết kế

Ứng dụng có hai đầu vào: Web (Spring MVC/Security) và CLI. Cả hai dự kiến dùng chung `service/`, `core/`, `model/` và `store/`; `JdbcRepository` lưu dữ liệu trong H2 dạng tệp. Thành viên và quản trị là tác nhân bên ngoài. Tệp sao kê được tạo từ dữ liệu giao dịch; bản sao lưu đi qua chức năng quản trị.

| Nguyên tắc Saltzer–Schroeder | Áp dụng cho MiniPay | Trạng thái v0 / việc cần giữ |
|---|---|---|
| Mặc định từ chối | Mọi đường dẫn web cần đăng nhập; chỉ `/login`, `/register`, `/css/**`, `/error` được công khai. Đường dẫn `/admin/**` chỉ dành cho ADMIN. | Chưa đạt: `SecurityConfig` cho phép `/h2-console/**` công khai; `/admin/**` chỉ cần đăng nhập, chưa cần ADMIN. |
| Quyền tối thiểu | Tài khoản DB chỉ có quyền cần thiết; MEMBER không có quyền quản trị; `club` chỉ nhận phí, không đăng nhập. | Chưa đạt: DB dùng `sa` không mật khẩu; dịch vụ chưa kiểm tra vai trò tại mọi nghiệp vụ quản trị. |
| Điều hòa hoàn toàn | Kiểm tra quyền ở service cho mọi lần đọc/ghi, đồng thời bảo vệ endpoint tại Web. | Chưa đạt: `getTx`, `pending`, `audit`, `users`, `approve`, `reject`, backup không kiểm tra quyền/quan hệ đầy đủ ở service. |
| Phân tách đặc quyền | Người tạo giao dịch lớn không được tự duyệt; cân nhắc duyệt hai người cho thao tác đặc biệt. | Quy tắc bốn mắt là yêu cầu; mã v0 chưa kiểm tra vai trò hoặc cấm tự duyệt. |
| Cơ chế kinh tế | Dùng lõi nhỏ có trách nhiệm rõ, ít phụ thuộc và giao diện adapter cho lưu trữ. | Được hỗ trợ bởi các package riêng; không thêm framework vào `core/`. |
| Thiết kế mở | Thuật toán công khai; hệ thống không dựa vào việc giấu thiết kế hoặc thuật toán. Bí mật vận hành phải lấy từ cấu hình an toàn, không hard-code. | Đạt về tính minh bạch của thuật toán, chưa đạt về quản lý bí mật: `application.properties` đọc mật khẩu admin từ biến môi trường nhưng `Bootstrap` dùng `admin123` nếu thiếu. `AuthService` gọi `PasswordHasher`; mã băm SHA-1 không muối là lỗi mật khẩu V07 riêng. |
| Chấp nhận tâm lý | Thông báo thao tác dễ hiểu nhưng không lộ stack trace, SQL hay chi tiết nội bộ. | Chưa đạt: cấu hình hiển thị stack trace/message; `AuthService` còn phân biệt user không tồn tại và sai mật khẩu. |

## 2. Bề mặt tấn công

| Nhóm điểm vào | Ví dụ trong mã / cấu hình | Đánh giá và hướng thu hẹp |
|---|---|---|
| Biểu mẫu Web | đăng ký, đăng nhập, nạp, chuyển, tìm kiếm lịch sử, duyệt/từ chối, upload backup | Dữ liệu xấu/tạo tài khoản hàng loạt; số âm/quá lớn; truy vấn injection. Giới hạn dữ liệu, bật CSRF và kiểm quyền ở service. |
| URL và tham số | `/tx/{id}`, `q`, `page`, `size`, `/admin/approve/{id}` | IDOR, injection và DoS. Kiểm quyền đối tượng, tham số hóa truy vấn, giới hạn page/size và trả 404 khi không có quyền. |
| Tệp | CSV export và backup upload/download | Chuẩn hóa đường dẫn, allowlist tên; giới hạn kích thước upload; định dạng backup không thực thi mã. |
| Console quản trị DB | `/h2-console/**` | Loại bỏ khỏi bản chạy ứng dụng; tắt `spring.h2.console.enabled`. |
| Cổng và bind mạng | HTTP cổng 8080, `server.address=0.0.0.0` | Chỉ mở cổng cần thiết; bind `127.0.0.1` khi chạy cục bộ hoặc cấu hình ingress có kiểm soát. |
| CLI | Các lệnh nhập liệu trong `MiniPayCli` | Không được coi việc không có HTTP là ranh giới xác thực; kiểm tra dữ liệu và quyền tại service. Bổ sung từ phản biện B để bao phủ cả đầu vào CLI. |

**Phản biện B cho bảng A:** Bảng của A bám đúng cấu hình Web và lớp dịch vụ. Bổ sung `MiniPayCli` vào bề mặt tấn công vì CLI cũng gọi service; ở nguyên tắc thiết kế mở cần dẫn cả `AuthService` và `PasswordHasher`. Đối chiếu mã cho thấy thuật toán không bị che giấu (phần minh bạch đạt), nhưng v0 vẫn dùng mật khẩu admin mặc định khi thiếu cấu hình; SHA-1 không muối là điểm yếu của cơ chế xác thực V07, cần tách khỏi đánh giá tính mở của thiết kế.

## 3. DFD mức 1 và ranh giới tin cậy

```mermaid
flowchart LR
  M[Thành viên] -->|F1: biểu mẫu / CLI, dữ liệu không tin cậy| TB1{{TB1: ranh giới client / ứng dụng}}
  A[Quản trị] -->|F2: admin, duyệt, upload backup không tin cậy| TB1
  TB1 --> W[Web / CLI]
  W -->|F3: id, q, page, size, phiên| S[Dịch vụ nghiệp vụ]
  S -->|F4: kết quả / thông báo lỗi| W
  subgraph TB2[TB2 — ranh giới ứng dụng / lưu trữ]
    H[(H2: users, accounts, txs, audit)]
    Q[(Hàng đợi logic: các Tx PENDING trong H2)]
    X[Tệp CSV / tệp backup]
  end
  S -->|F5: SQL qua JdbcRepository| H
  S -->|F6: tạo / duyệt Tx| Q
  S -->|F7: xuất sao kê / backup| X
  W -->|F8: upload backup không tin cậy| S
  S -.->|F8b qua TB2: dữ liệu backup không tin cậy nếu được khôi phục vào DB| H
```

TB1 là ranh giới client–ứng dụng: mọi dữ liệu người dùng nhập qua Web/CLI đều không tin cậy. TB2 là ranh giới ứng dụng–lưu trữ: truy vấn đi qua `JdbcRepository`; file nhập/xuất cần được kiểm tra và bảo vệ riêng. `Q` là biểu diễn logic của các dòng `Tx` có trạng thái `PENDING` trong H2, không phải queue service riêng. Trong mã v0, F8 tải file vào `BackupService` nhưng `AdminController.restore` chỉ đọc/đếm bản ghi, chưa ghi dữ liệu khôi phục trở lại H2; mũi tên nét đứt thể hiện luồng persistence cần có khi chức năng restore được triển khai đầy đủ.

## 4. STRIDE

| Luồng / kho | S — Giả mạo | T — Sửa đổi | R — Chối bỏ | I — Lộ thông tin | D — Từ chối dịch vụ | E — Nâng quyền |
|---|---|---|---|---|---|---|
| F1/F2, người dùng → Web/CLI qua TB1 | Chiếm phiên hoặc giả tài khoản bằng thông tin xác thực yếu (V10) | Sửa `id`, số tiền, hoặc dữ liệu gửi lên (V08, V14) | Phủ nhận thao tác nếu audit không đáng tin (V01) | Phản hồi lỗi tiết lộ chi tiết nội bộ (V18) | Gửi lượng lớn yêu cầu / đầu vào không giới hạn (V04, V07) | Thành viên gọi đường dẫn quản trị (V11) |
| F3, Web/CLI → LedgerService | Principal không khớp actor truyền cho service (V10) | Số tiền âm, sửa chủ thể/giao dịch (V08, V14) | Không ghi actor và thời điểm có thể làm khó truy vết (V01) | IDOR khi đọc giao dịch không thuộc actor (V08) | Đầu vào lớn hoặc truy vấn tốn tài nguyên (V04) | Gọi trực tiếp hàm quản trị từ Web/CLI (V11) |
| F4, service → Web/CLI (kết quả / lỗi) | Giả mạo nội dung phản hồi nếu kênh truyền không được bảo vệ (V10) | Nội dung do người dùng kiểm soát bị phản chiếu không mã hóa (V06) | Không lưu sự kiện lỗi/thao tác có thể bị phủ nhận (V01) | Stack trace, exception, binding errors bị lộ (V18) | Lỗi lặp hoặc phản hồi lớn gây cạn tài nguyên (V04, V18) | Hiển thị dữ liệu quản trị cho MEMBER nếu kiểm quyền thiếu (V11) |
| F5, service → H2 qua JdbcRepository | Mạo danh ứng dụng nếu thông tin DB bị lộ (V10) | SQL injection hoặc sửa bản ghi trái phép (V05) | Sửa/xóa audit làm suy yếu điều tra (V01) | Đọc dữ liệu H2 vượt quyền hoặc lộ lỗi DB (V08, V18) | Tệp DB đầy/hỏng hoặc truy vấn không giới hạn (V04) | Tài khoản DB quá rộng hoặc truy cập sai vai trò (V11) |
| F6 / kho hàng đợi, các Tx `PENDING` | Gửi yêu cầu duyệt dưới danh tính admin bị chiếm (V10) | Duyệt/từ chối lặp, cập nhật tranh chấp hoặc thay đổi trạng thái (V12, V13) | Admin có thể phủ nhận quyết định nếu audit thiếu actor (V01) | Lộ người gửi, người nhận, số tiền giao dịch chờ (V08) | Backlog giao dịch chờ làm chậm xử lý (V04) | MEMBER gọi approve/reject hoặc ADMIN tự duyệt (V11) |
| F7, xuất CSV / backup | Phiên admin bị chiếm để tải backup (V10) | Path traversal tên tệp; CSV chứa ô công thức (V02, V17) | Thiếu audit việc xuất tệp (V01) | CSV/backup chứa dữ liệu tài khoản và giao dịch | Xuất khối dữ liệu quá lớn gây cạn bộ nhớ (V04) | Truy cập chức năng export/backup vượt role (V11) |
| F8, upload backup → BackupService; dữ liệu phục hồi nếu ghi sẽ qua TB2 | Upload bằng phiên admin bị chiếm (V10) | Tệp bị sửa hoặc payload Java serialization (V16) | Thiếu dấu vết nhập tệp làm yếu điều tra (V01) | Backup chứa dữ liệu giao dịch riêng tư | Upload lớn hoặc `readObject()` gây DoS/RCE (V16) | Lạm dụng endpoint admin/restore (V11, V16) |
| Kho H2 (`users`, `accounts`, `txs`, `audit`) | Mạo danh tiến trình có quyền mở DB nếu credential lộ (V10) | SQLi và sửa số dư/giao dịch/log (V05, V12) | Sửa audit làm mất khả năng truy vết (V01) | Lộ dữ liệu khi đọc tệp H2 hoặc dump (V08, V18) | Mất/đầy tệp H2 làm dừng Web và CLI (ARA-02) | DB `sa` có quyền quá rộng (ARA-02) |
| Kho logic hàng đợi `PENDING` trong H2 | Giả danh người duyệt (V10) | TOCTOU hoặc quyết định trùng trạng thái (V12, V13) | Không thể quy trách nhiệm nếu audit không gắn actor (V01) | Lộ nội dung giao dịch chờ (V08) | Tích lũy backlog khi không xử lý được (ARA-04) | Bỏ kiểm role hoặc vi phạm bốn mắt (V11, ARA-03) |
| Tệp CSV / backup | Nguồn upload không đáng tin hoặc phiên admin giả mạo (V10) | Path traversal, CSV injection, serialization payload (V02, V16, V17) | Không lưu log export/import (V01) | Tệp chứa dữ liệu cá nhân/giao dịch (A07) | Tệp lớn hoặc hỏng chiếm dung lượng (V04, ARA-02) | Tệp backup dùng để tác động chức năng restore (V11, V16) |

### Phản biện STRIDE của người tổng hợp

Tài liệu bàn giao có bảng STRIDE của B nhưng không có phản hồi review riêng từ A. Vì vậy phần này ghi nhận review kỹ thuật của người tổng hợp, không gán kết quả cho A:

- Mối đe dọa `sa` không mật khẩu thuộc luồng ứng dụng–DB (F5/TB2), không phải giả mạo người dùng ở F1/F2; V10 cũng bao gồm mật khẩu admin mặc định và bảo vệ phiên.
- Thay `id` để đọc giao dịch nên được phân loại rõ là Information Disclosure/IDOR; thay `id` để thao tác tài khoản có thể thành Tampering/Elevation. Tự duyệt giao dịch thuộc kiểm soát phân quyền/bốn mắt (Elevation), ngoài Tampering.
- ReDoS và khóa tài khoản hàng loạt được nêu trong bảng STRIDE nhưng chưa có căn cứ trong mã v0: `Validators` hiện không dùng regex và `AuthService` chưa triển khai khóa tạm. Thay bằng rủi ro xác thực không giới hạn và đầu vào không giới hạn V04/V07, hoặc giữ như kịch bản cần kiểm chứng chứ không khẳng định đã có.
- HMAC/chữ ký chỉ xác nhận tính toàn vẹn backup khi khóa được giữ ngoài tệp và có quản lý vòng đời. Trước hết v0 cần bỏ Java deserialization không an toàn; checksum tự tính từ chính file upload không chặn kẻ tấn công chủ động.
- F8 hiện mới đọc/đếm bản ghi, chưa phục hồi vào DB; đề xuất kiểm tra khôi phục phải được kiểm chứng khi có persistence thực sự.

## 5. ARA — Phân tích rủi ro kiến trúc

Thang ưu tiên lấy từ risk register hiện có: xác suất và tác động 1–3; mọi rủi ro có tác động 3 xếp mức Cao, các mục còn lại theo mức trong sổ hiện hành. Các rủi ro dưới đây phản ánh mã v0 và được liên kết trong `risk_register.csv`.

| ID | Rủi ro kiến trúc, nguyên nhân và ảnh hưởng | Mức | Xử lý / kiểm chứng cần có |
|---|---|---|---|
| ARA-01 | Tài khoản hệ thống `club` là điểm nóng duy nhất nhận toàn bộ phí. Lỗi dữ liệu hoặc mất quyền truy cập tài khoản này làm sai lệch đối soát và ảnh hưởng mọi giao dịch có phí. | Cao | Ghi sổ phí có đối soát, ràng buộc số dư và audit; theo dõi tổng phí và chênh lệch. Kiểm tra bất biến tổng tiền bằng test nghiệp vụ. |
| ARA-02 | H2 file là kho dữ liệu đơn lẻ gắn với đĩa cục bộ. Hỏng/đầy đĩa, khóa tệp, mất máy hoặc mất file làm ngừng cả Web và CLI; cấu hình hiện dùng `sa` không mật khẩu. | Cao | Quyền file tối thiểu, mật khẩu DB ngoài repo, backup định kỳ có kiểm tra khôi phục và giám sát dung lượng. Kiểm tra phục hồi trên bản sao tách biệt. |
| ARA-03 | ADMIN có bề mặt quyền rộng (duyệt, audit, users, backup/restore). v0 chỉ yêu cầu đăng nhập ở Web và các service chưa áp dụng phân quyền đầy đủ; tài khoản bị chiếm có thể ảnh hưởng toàn hệ thống. | Cao | Tách quyền theo hành động, bắt buộc role ADMIN tại Web và service, xác thực lại cho thao tác rủi ro, log người thao tác; kiểm thử truy cập MEMBER và gọi service trực tiếp. |
| ARA-04 | Kiểm tra trạng thái `PENDING` và ghi số dư/trạng thái là nhiều bước. Nếu không nằm trong một giao dịch và cập nhật có điều kiện thì hai yêu cầu đồng thời có thể chi tiêu kép hoặc duyệt trùng (TOCTOU). | Cao | Khóa tài khoản theo ID, transaction nguyên tử và chuyển trạng thái `WHERE status='PENDING'`; kiểm tra kết quả cập nhật. Chạy test cạnh tranh cho repository H2. |
| ARA-05 | Backup v0 dùng Java serialization và `readObject()` trên dữ liệu upload; mã độc có thể chạy trước khi ép kiểu, gây RCE/DoS. Backup còn là bản sao chứa dữ liệu giao dịch. | Cao | Chuyển sang định dạng văn bản có schema/phiên bản, giới hạn kích thước, kiểm tra toàn bộ trường, bảo vệ quyền truy cập và mã hóa/lưu trữ backup an toàn. Test payload không được thực thi và kiểm tra round-trip. |

## 6. ADR — Quyết định kiến trúc

### ADR-001 — Biểu diễn tiền bằng số nguyên `long` đồng

- **Trạng thái:** Chấp nhận.
- **Bối cảnh:** Số dư và giao dịch phải chính xác; số thực nhị phân có thể làm tròn sai, nhất là khi tính phí nhỏ.
- **Quyết định:** Lưu số tiền theo đơn vị đồng bằng `long`; phân tích chuỗi tại biên hệ thống, kiểm tra miền hợp lệ và dùng phép toán phát hiện tràn (`Math.*Exact`). Không dùng `double` cho tiền.
- **Hệ quả:** Phép tính có thể kiểm tra được và không có sai số nhị phân; mọi phép cộng/trừ cần xử lý tràn rõ ràng. Mã v0 lưu trường tiền dạng `long`, nhưng `Money.fee` vẫn dùng `double`, `Money.add` và phép tính trong `LedgerService` không chặn tràn, còn `Money.parse` chấp nhận miền không hợp lệ (V14–V15). Quyết định này mô tả kiến trúc đích, chưa phải tình trạng triển khai.
- **Kiểm chứng:** `Lab7MoneyAndDataTest` và kiểm tra tính chất phí/bảo toàn số dư.

### ADR-002 — Lõi nghiệp vụ không phụ thuộc Spring

- **Trạng thái:** Chấp nhận.
- **Bối cảnh:** Web và CLI cần dùng chung quy tắc nghiệp vụ; phụ thuộc framework trong lõi cản trở tái sử dụng và kiểm thử.
- **Quyết định:** `model`, `core`, `service`, `store` và `cli` không import Spring hoặc phụ thuộc package `web`. Web là adapter; repository là abstraction do service gọi.
- **Hệ quả:** Có thể thay giao diện hoặc kho dữ liệu mà không viết lại quy tắc nghiệp vụ. Đổi lại, ranh giới giữa adapter và service phải rõ, và kiểm quyền phải nằm trong service.
- **Kiểm chứng:** `ArchitectureRulesTest.coreLayersDoNotDependOnSpringOrWeb`.

### ADR-003 — Bảo mật theo nhiều lớp

- **Trạng thái:** Chấp nhận; triển khai v0 chưa hoàn tất.
- **Bối cảnh:** Bộ lọc Web không bảo vệ lời gọi từ CLI hoặc lời gọi trực tiếp tới service; kiểm tra tại service không thể thay thế ràng buộc tính toàn vẹn của kho dữ liệu.
- **Quyết định:** Kết hợp xác thực/CSRF/role tại Web, kiểm tra danh tính–vai trò–quyền đối tượng và quy tắc nghiệp vụ tại service, cùng ràng buộc DB như khóa duy nhất, số dư không âm và cập nhật trạng thái có điều kiện.
- **Hệ quả:** Một lớp bị bỏ sót không lập tức cho phép vượt toàn bộ bảo vệ; quy tắc được bảo vệ ở mỗi ranh giới. Cần tránh các kiểm tra không nguyên tử khi có cạnh tranh.
- **Kiểm chứng:** `WebSecurityTest`, `Lab5AccessTest`, `Lab6RaceH2Test`; `ArchitectureRulesTest.onlyStoreLayerTouchesJdbc` giữ JDBC trong store.

### ADR-004 — Tài khoản CSDL của ứng dụng không cần quyền DDL sau khi khởi tạo

- **Trạng thái:** Chấp nhận làm kiến trúc đích; v2 chưa triển khai (ứng dụng vẫn kết nối bằng `sa`).
- **Bối cảnh:** Lab 4 đã tham số hóa toàn bộ truy vấn trong `JdbcRepository` (V05), chặn SQL injection ở tầng câu lệnh. Tuy nhiên nếu còn lỗi sót ở truy vấn khác trong tương lai, hậu quả vẫn phụ thuộc vào quyền của tài khoản CSDL đang dùng. `initSchema()` hiện chạy DDL (`CREATE TABLE IF NOT EXISTS ...`) bằng chính tài khoản `sa` mà ứng dụng dùng để đọc/ghi dữ liệu nghiệp vụ.
- **Quyết định:** Tách tài khoản khởi tạo lược đồ (chạy DDL một lần khi triển khai) khỏi tài khoản chạy ứng dụng; tài khoản chạy chỉ cần quyền DML (SELECT/INSERT/UPDATE) trên `users`, `accounts`, `txs`, `audit`, không có quyền `CREATE`/`DROP`/`ALTER`. Mật khẩu CSDL lấy từ cấu hình ngoài mã nguồn (biến môi trường hoặc secret store), không để trống như hiện tại.
- **Hệ quả:** Một lỗi SQL injection sót lại (ví dụ dạng stacked query) không thể `DROP TABLE` hay `ALTER` lược đồ, giảm mức độ nghiêm trọng dù không loại bỏ hoàn toàn rủi ro. Cần thêm bước migration/khởi tạo tách biệt khi triển khai thật, không chỉ chạy `initSchema()` trong constructor của repository.
- **Kiểm chứng:** `Lab4InjectionH2Test.v05_stackedStatementsDoNotRun` và payload bổ sung của nhóm `v05_groupPayloadStackedUpdateDoesNotRun` xác nhận stacked query không còn thực thi được ở tầng câu lệnh (nhờ `PreparedStatement`); việc giới hạn quyền tài khoản CSDL là lớp phòng thủ bổ sung, chưa được kiểm chứng bằng test tự động vì v2 chưa đổi cấu hình kết nối.

## 7. Kiểm tra kiến trúc

`ArchitectureRulesTest` kiểm tra ba quy tắc: lõi không phụ thuộc Spring/Web; JDBC chỉ ở `store` (ngoại lệ kiểu `SQLException`); và API Java serialization chỉ ở `BackupService`. Lệnh `mvn -q -Dtest=ArchitectureRulesTest test` đã chạy trong `starter/`: 3 test, 0 failure, 0 error, 0 skipped. Log được lưu tại [`evidence/lab2/architecture_rules.txt`](../evidence/lab2/architecture_rules.txt). Quy tắc mới cô lập vị trí serialization nhưng không khẳng định cách dùng `ObjectInputStream` trong v0 là an toàn.
