# Lab 3 — Đầu vào, chuỗi định dạng, đường dẫn, nhật ký (Tuần 3) · phiên bản đạt: v1

**Sửa:** V01 (log injection), V02 (path traversal), V03 (format string), V04 (kiểm tra đầu vào). **Test cần xanh:** `Lab3InputTest` (4 test).

## Bối cảnh
Java không có tràn bộ đệm nhưng *nguyên nhân gốc vẫn còn*: dữ liệu không tin cậy bị hiểu theo nghĩa khác. Ở MiniPay: ghi chú/tên chèn `\n` vào log; tên tệp có `../`; mẫu biên nhận `%1$s %n %999999999d` được `String.format` thực thi; phân trang/từ khóa không giới hạn.

| Lỗi ở C | Biểu hiện ở MiniPay | Mã |
|---|---|---|
| `printf(user)` | `String.format(mauNguoiDung, ...)` ném `IllegalFormatException`, lộ đối số, tốn CPU/bộ nhớ | V03 |
| `strcpy` không giới hạn | tham số/ghi chú/từ khóa không giới hạn độ dài | V04 |
| Ghi ngoài vùng đệm | ghi/đọc tệp ngoài thư mục xuất | V02 |
| Chèn định dạng log | `\n` giả mạo dòng nhật ký | V01 |

## Bước 1. `Validators`: chuẩn hóa rồi mới kiểm tra danh sách trắng
`canonical` (NFC, giới hạn độ dài, từ chối ký tự điều khiển) → `username` (`[A-Za-z0-9._-]{3,32}`, dùng `matches` toàn chuỗi), `memo` (≤140), `requestId` (`[A-Za-z0-9-]{8,36}`), `keyword` (≤64), `page` (0..10000), `pageSize` (1..100). Gợi ý:
```java
public static String canonical(String s, int maxLen, boolean allowNewlines) {
    String n = Normalizer.normalize(s, Normalizer.Form.NFC);
    if (n.length() > maxLen) throw new IllegalArgumentException("too long");
    for (char ch : n.toCharArray()) if (Character.isISOControl(ch) || Character.getType(ch) == Character.FORMAT) throw new IllegalArgumentException("control character");
    return n;
}
```
> Bẫy: `Pattern.matcher(s).find()` hoặc `^...$` với `$` khớp trước `\n` cuối. Dùng `matches()`.

## Bước 2. V03: mẫu biên nhận
```java
// Không an toàn
return String.format(template, id, from, to, amount);
// An toàn: chỉ thay các chỗ trống ${from} ${to} ${amount} ${id}
Matcher m = Pattern.compile("\\$\\{(from|to|amount|id)}").matcher(canonical(template, 200, false));
```
Quy tắc nhóm: **không** dùng `String.format`, `MessageFormat`, `formatted()` với chuỗi mẫu có nguồn từ người dùng.

## Bước 3. V02: đường dẫn tệp
Ba lớp: (a) tên theo danh sách trắng `[A-Za-z0-9_-]{1,40}`; (b) máy chủ ghép tên (`<userId>-<name>.csv`); (c) `normalize()` rồi kiểm `base.equals(target.getParent())`. Ghi bằng `CREATE_NEW` (không ghi đè, cũng loại TOCTOU kiểu "kiểm tra tồn tại rồi ghi").

## Bước 4. V01: nhật ký
`SafeLog.sanitize`: thay `\n`, `\r`, ký tự điều khiển/định dạng bằng dạng thoát, cắt ≤200 ký tự; `SafeLog.event(name, k, v, ...)` luôn đi qua `sanitize`. Ghi **tên sự kiện cố định** + cặp khóa=giá trị.

## Kiểm thử và công cụ
```bash
mvn -q -Dtest=Lab3InputTest test        # phải 4/4 xanh
```
Bằng chứng trước/sau: đầu ra `mvn test` ở v0 (đỏ) và v1 (xanh) lưu `evidence/lab3/`.

## Lỗi thường gặp
Chỉ chặn `../` (danh sách đen) mà quên `..\`, đường dẫn tuyệt đối, ký tự NUL; chuẩn hóa *sau* khi kiểm tra; sửa V03 bằng cách "thoát `%`" thay vì bỏ hẳn `String.format`; ghi log đã làm sạch nhưng `audit` lưu bản thô.

## Sản phẩm nộp và tiêu chí hoàn thành
`Validators`, `SafeLog`, `ReceiptTemplate`, `ExportService` đã sửa; 4 test xanh; bảng triage V01–V04 (nguyên nhân gốc, cách sửa, test); tag `v1`. **Mục báo cáo:** Xử lý đầu vào và chuỗi.
