# Lab 8 — Phân tích tĩnh, kiểm thử thuộc tính/fuzz, kiểm thử động và cổng CI (Tuần 8, Pha 4–5) · phiên bản đạt: v6

**Test cần xanh:** `Lab8PropertyTest` (5) cùng **toàn bộ** test khác. Công cụ: SpotBugs + Find Security Bugs, JaCoCo, OWASP ZAP, GitHub Actions.

## Bước 1. SAST
```bash
mvn -q verify                       # chạy test, JaCoCo, SpotBugs (cổng: lỗi mức Medium trở lên làm hỏng build)
mvn spotbugs:gui                    # xem chi tiết (tùy chọn)
```
Chạy trên `starter` trước để có số đo "trước": mong đợi cảnh báo `SQL_INJECTION_JDBC`, `PATH_TRAVERSAL_IN`, `OBJECT_DESERIALIZATION`, `CRLF_INJECTION_LOGS`, `WEAK_MESSAGE_DIGEST_SHA1`, `PREDICTABLE_RANDOM`... (dựa trên `findsecbugs`). Lưu `target/spotbugsXml.xml` vào `evidence/lab8/`.

## Bước 2. Triage mọi phát hiện (`docs/triage.csv`)
Mỗi dòng: `id, công cụ, quy tắc, vị trí, phân loại (TP/FP), hành động (đã sửa/loại trừ), lý do`. Loại trừ chỉ qua `spotbugs-exclude.xml` **kèm một dòng lý do**. Không `@SuppressFBWarnings` im lặng.

## Bước 3. Kiểm thử thuộc tính và fuzz
Tương đương Hypothesis/Atheris ở bản Python, dùng sinh ngẫu nhiên có **seed cố định** (tái lập được) — hoặc jqwik/Jazzer nếu muốn:
- `Money.parse` với 20.000 chuỗi ngẫu nhiên: chỉ ném `IllegalArgumentException`, giá trị trả về luôn trong miền.
- Thuộc tính của phí: ≥1, làm tròn lên, đơn điệu.
- **Chuỗi thao tác ngẫu nhiên** (nạp, chuyển, duyệt/từ chối) giữ bất biến: số dư ≥ 0 và bảo toàn tiền.
- `SafeLog.sanitize` không để lại ký tự điều khiển; `Csv.cell` không để lại ký tự công thức đầu ô.
Mở rộng: thêm một thuộc tính của nhóm và một harness fuzz cho `BackupService.importArchive` (dữ liệu ngẫu nhiên không được gây ngoại lệ ngoài `IllegalArgumentException`/`ServiceException`).

## Bước 4. Quan sát tài nguyên ("sanitizer" tương đương)
Chạy test với `-Xmx256m` và `-XX:+HeapDumpOnOutOfMemoryError`; theo dõi số luồng (`jcmd <pid> Thread.print`) trong `Lab6RaceTest`; kiểm tra giới hạn kích thước (thân yêu cầu 1 MB, sao lưu 5 MB).

## Bước 5. DAST và kiểm thử dựa trên rủi ro
```bash
docker run --rm -t --network host ghcr.io/zaproxy/zaproxy:stable zap-baseline.py -t http://127.0.0.1:8080 -r zap.html
```
Chạy với bản đã sửa của nhóm đang chạy (`MINIPAY_COOKIE_SECURE=false` khi chạy HTTP cục bộ). So sánh với bản v0 (tag `v0`). Với mỗi rủi ro **Cao** trong bảng rủi ro, có ít nhất một test tự động hoặc một kịch bản thủ công có bằng chứng.

## Bước 6. Cổng CI
`.github/workflows/ci.yml` (`starter/` chỉ có CI tối thiểu `mvn -B test`; nhóm nâng cấp thành): `mvn -B verify` (test + SpotBugs) → `dependency-check` (hằng tuần/trước phát hành) → tải lên báo cáo. Bảo vệ `main`: bắt buộc CI xanh, một reviewer không phải tác giả. **Chứng minh cổng hoạt động**: đưa lại V12 (xóa `lockAccounts`) trong một PR thử và chụp CI đỏ.

## Lỗi thường gặp
Tắt cảnh báo để CI xanh; fuzz không seed (không tái lập); coi ZAP baseline "sạch" là an toàn (baseline là quét thụ động); đo độ phủ nhưng không nhìn vào đường đi lỗi.

## Sản phẩm nộp
`docs/triage.csv`, báo cáo SpotBugs trước/sau, kết quả ZAP, CI xanh, bảng số đo (test đỏ → xanh, cảnh báo SAST trước/sau, độ phủ), tag `v6`. **Mục báo cáo:** Kiểm thử bảo mật và số đo.
