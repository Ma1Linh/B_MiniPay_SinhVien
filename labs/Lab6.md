# Lab 6 — Điều kiện tranh chấp và toàn vẹn số tiền (Tuần 6) · phiên bản đạt: v4

**Sửa:** V12 (chi tiêu kép), V13 (không idempotent; duyệt hai lần). **Test cần xanh:** `Lab6RaceTest` (6) và `Lab6RaceH2Test` (cùng 6 test qua giao dịch H2 thật).

## Bối cảnh
`LedgerService.transfer` ở v0: *đọc số dư → kiểm tra → (độ trễ cổng thanh toán, 3 ms) → ghi số dư cũ trừ đi*. 20 yêu cầu đồng thời đều thấy "đủ tiền" và đều ghi từ giá trị cũ (mất cập nhật). Python có GIL che một phần; **Java không**: luồng thật chạy song song. Bất biến cần giữ: **số dư ≥ 0** và **tổng số dư + tiền đang giữ chờ duyệt = tổng tiền đã nạp**.

## Bước 1. Giao dịch + khóa theo thứ tự (V12)
```java
return repo.inTransaction(() -> {
    Map<Long, Account> m = byId(repo.lockAccounts(from, to, club));   // SELECT ... WHERE id IN (...) ORDER BY id FOR UPDATE
    Optional<Tx> dup = repo.findTxByRequest(from, requestId);          // idempotent (V13)
    if (dup.isPresent()) return dup.get();
    if (m.get(from).balance() < total) throw new ServiceException.Insufficient();
    ... tính MỌI số dư mới trước, rồi mới insertTx/setBalance ...
});
```
**Thứ tự khóa theo `id` tăng dần** để A→B và B→A cùng lúc không deadlock (`crossTransfersDoNotDeadlock`). Tính trước mọi số dư mới (`Money.add` có thể ném) để không ghi dở dang. Lớp cuối: ràng buộc `CHECK (balance >= 0)` trong DDL.
> Đánh đổi: khóa hàng `club` khiến mọi chuyển tiền tuần tự hóa qua một hàng — chấp nhận ở quy mô câu lạc bộ; ghi vào ARA, phương án thay: cộng dồn phí theo lô.

## Bước 2. Idempotency (V13a)
Biểu mẫu mang `requestId` (UUID sinh khi mở trang). Khóa duy nhất `UNIQUE(from_acc, request_id)`; gửi lặp trả về giao dịch cũ. Nạp tiền dùng khóa `dep-<tài khoản>-<requestId>`.

## Bước 3. Khóa lạc quan cho duyệt (V13b)
```java
if (!repo.transitionTx(txId, PENDING, COMPLETED)) throw new ServiceException.Conflict("already processed");
// SQL: UPDATE txs SET status=? WHERE id=? AND status=?   -> 1 dòng đổi hay không
```
Chỉ **một** quản trị duyệt thành công; các lần khác nhận `Conflict`; từ chối sau khi đã duyệt cũng `Conflict`. Duyệt = ghi có người nhận và `club`; từ chối = hoàn lại **cả phí** cho người gửi.

## Kiểm thử và công cụ
```bash
mvn -q -Dtest='Lab6RaceTest,Lab6RaceH2Test' test
for i in 1 2 3 4 5; do mvn -q -Dtest=Lab6RaceTest test || break; done   # chạy lặp để bắt lỗi chập chờn
```
Test dùng `CountDownLatch` để cả luồng xuất phát cùng lúc. Với **v0**, `v12_*` báo "expected 9 but was 20".
Thử tay (web): mở hai tab `/transfer` cùng `requestId`, bấm gửi ở cả hai; hoặc `curl` 20 lệnh song song (`xargs -P 20`).

## Lỗi thường gặp
Dùng `synchronized` trên một phương thức rồi chạy hai tiến trình/hai thực thể (không bảo vệ CSDL dùng chung); khóa theo thứ tự "gửi → nhận" (deadlock); `SELECT` kiểm tra số dư *ngoài* giao dịch; trả `Insufficient` nhưng đã ghi `insertTx`; quên tính phí khi hoàn tiền.

## Sản phẩm nộp
Code sửa, 12 test xanh (6 bộ nhớ + 6 H2), mô tả bất biến và cách kiểm, bảng triage V12–V13, tag `v4`. **Mục báo cáo:** Tranh chấp và toàn vẹn dữ liệu.
