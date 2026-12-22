# Báo cáo Lab 3 — Xử lý đầu vào và chuỗi

## Phạm vi

Đã xử lý V01–V04 trong core và service, dùng chung cho lời gọi web/CLI qua `AuthService` và `LedgerService`.

| Mã | Nguyên nhân gốc | Cách sửa | Kiểm chứng |
|---|---|---|---|
| V01 / CWE-117 | Giá trị đầu vào được ghi nguyên văn vào audit/log, cho phép chèn dòng giả. | `SafeLog.sanitize` thoát ký tự điều khiển và Unicode format, giới hạn độ dài; `event` làm sạch tên và từng khóa/giá trị. | `Lab3InputTest.v01_logLinesCannotBeForged` |
| V02 / CWE-22 | Tên client được ghép thẳng vào đường dẫn và file cũ bị ghi đè. | Allowlist `[A-Za-z0-9_-]{1,40}`, resolve/normalize dưới base tuyệt đối, xác nhận parent, ghi bằng `CREATE_NEW`. | `Lab3InputTest.v02_exportRejectsPathTraversal` |
| V03 / CWE-134 | Template không tin cậy được đưa vào `String.format`. | Chỉ thay `${id}`, `${from}`, `${to}`, `${amount}` bằng `Matcher.quoteReplacement`; ký tự `%` được giữ nguyên như văn bản. | `Lab3InputTest.v03_receiptTemplateIsNotAFormatString` |
| V04 / CWE-20, CWE-400 | Username, memo, keyword và tham số phân trang không có giới hạn/kiểm tra miền. | NFC + chặn control/format; username và requestId allowlist; memo ≤140, keyword ≤64, page 0–10000, size 1–100. Áp dụng ở service entry points. | `Lab3InputTest.v04_parametersAreValidated` |

## Kiểm thử

Lệnh: `mvn -q -Dtest=Lab3InputTest test` trong `starter/`.

Kết quả: **4 test, 0 failure, 0 error, 0 skipped**. Tóm tắt nằm tại [lab3_tests.txt](../evidence/lab3/lab3_tests.txt).

Đã chạy baseline v0 từ `git archive HEAD` trong thư mục tạm độc lập: **4 test, 3 failure, 1 error**. Log đỏ đầy đủ: [lab3-v0-test.log](../evidence/lab3/lab3-v0-test.log). Bản v1 xanh ở trên được chạy từ workspace sau sửa.

Đã chạy `mvn -q test` để kiểm tra toàn repo. Suite chưa xanh vì các test Lab 4–8 và WebSecurity/WebCookie hiện thất bại trên mã của các lab sau (SQL injection, phân quyền, race condition, money/data và cookie). Kết quả chi tiết nằm trong Maven Surefire `starter/target/surefire-reports`; các test Lab 3 vẫn xanh. Tiến trình suite sau khi báo lỗi đã dừng ở WebCookieTest nên lệnh toàn repo không hoàn tất tự nhiên.

Tag `v1` chưa được tạo vì các sửa đổi đang nằm trong working tree chưa commit.
