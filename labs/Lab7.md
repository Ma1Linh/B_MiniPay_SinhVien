# Lab 7 — Miền giá trị, tiền, giải tuần tự hóa, CSV và phụ thuộc (Tuần 7) · phiên bản đạt: v5

**Sửa:** V14, V15, V16, V17, V19 (phần phụ thuộc). **Test cần xanh:** `Lab7MoneyAndDataTest` (10 test).

## Bước 1. Miền giá trị và tiền (V14)
`Money.parse` chỉ nhận **chuỗi chữ số ASCII** `[0-9]{1,13}`, trong `[1, 10^12]` (từ chối `-100`, `0`, `NaN`, `1e5`, `1.5`, dấu cách giữa, chữ số Ả Rập, `9223372036854775807`). `Money.add` dùng `Math.addExact` + trần số dư 10^15. Nạp ≤ 20.000.000. Dùng `long` đồng, **không** `double`/`float`. Nếu sau này cần số lẻ: `BigDecimal` + `RoundingMode` tường minh.

## Bước 2. Làm tròn phí (V15)
```java
// Không an toàn: (long)(amount * 0.005)  -> fee(199) = 0 ; mất chính xác khi amount > 2^53
// An toàn:
long scaled = Math.multiplyExact(amount, FEE_BPS);       // 50 điểm cơ bản
long fee = Math.max((scaled + 9_999) / 10_000, MIN_FEE); // làm tròn LÊN, tối thiểu 1 đồng
```
Chính sách làm tròn ghi vào ADR (ở đây có lợi cho câu lạc bộ, chống "salami": chia nhỏ để né phí). Test thuộc tính: `fee*10000 >= amount*50` và `fee` không giảm theo `amount`.

## Bước 3. V16: không giải tuần tự hóa dữ liệu không tin cậy
Tấn công mô phỏng: `EvilPayload` (lớp trong test) đặt cờ `triggered` trong `readObject` — trong đời thực là một chuỗi gadget chạy mã. Với v0, `importArchive` gọi `readObject` **trước** khi ép kiểu nên cờ được bật.
Sửa theo hai tầng:
1. **Đổi định dạng** sang văn bản thuần `MPBK1` (dòng tab-phân cách, ghi chú Base64, phân tích chặt: số dòng ≤ 100.000, miền giá trị từng trường, `TxStatus.valueOf`).
2. Định dạng cũ nếu *buộc* hỗ trợ: tắt mặc định (`-Dminipay.legacyBackup=true` mới bật) và đặt **`ObjectInputFilter` danh sách trắng trước `readObject`**:
```java
in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
  "maxdepth=3;maxrefs=200000;maxbytes=5000000;maxarray=200000;"
  + "vn.phenikaa.minipay.service.BackupService$ArchiveRow;java.util.ArrayList;java.lang.Object;!*"));
```
> `java.lang.Object` cần vì `ArrayList.readObject` kiểm tra mảng nội bộ `Object[]` qua bộ lọc; thiếu mục này, bản sao lưu hợp lệ cũng bị từ chối (hãy tự tái hiện lỗi này).
Quy tắc: bộ lọc là **lớp phụ**, đích cuối là bỏ serialization nhị phân.

## Bước 4. V17: CSV injection
Ô bắt đầu bằng `= + - @ TAB CR` được chèn tiền tố `'`; sau đó trích dẫn theo RFC 4180. Ghi chú `=HYPERLINK("http://evil","x")` phải thành `"'=HYPERLINK(""http://evil"",""x"")"`. Gửi kèm `Content-Disposition: attachment` và `nosniff`.

## Bước 5. V19: phụ thuộc và chuỗi cung ứng
Cố định phiên bản (không `LATEST`/`RELEASE`/dải `[1,)`); `mvn dependency:tree > evidence/lab7/deps.txt`; chạy `mvn org.owasp:dependency-check-maven:check` (đặt `NVD_API_KEY` để nhanh); mọi mục loại trừ nằm trong `dependency-check-suppressions.xml` với **lý do và ngày xem xét lại**. Bật Dependabot/Renovate.

## Kiểm thử và công cụ
```bash
mvn -q -Dtest=Lab7MoneyAndDataTest test
mvn org.owasp:dependency-check-maven:check
```

## Lỗi thường gặp
Chặn số âm nhưng quên `0` hoặc trần trên; kiểm tra `amount > balance` mà `amount + fee` tràn; sửa V16 bằng cách `catch ClassCastException` (mã gadget đã chạy rồi); đặt bộ lọc *sau* `readObject`; bộ lọc cho phép cả gói `java.util.*`.

## Sản phẩm nộp
Code sửa, 10 test xanh, ADR "làm tròn tiền" và "định dạng sao lưu", `deps.txt` và báo cáo dependency-check, triage V14–V17, V19, tag `v5`. **Mục báo cáo:** Miền giá trị, tuần tự hóa và chuỗi cung ứng.
