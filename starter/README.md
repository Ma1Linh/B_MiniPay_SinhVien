# MiniPay — starter (v0, CỐ Ý CÓ LỖI)

Điểm xuất phát của bài tập lớn đề tài B. **19 khuyết tật V01–V19** được gắn thẻ trong chú thích (`grep -rn "V0\|V1" src/main`). Không triển khai ra mạng.

- Test đã viết sẵn ở `src/test/java`: chạy `mvn test` sẽ thấy nhiều test **đỏ** — mỗi test đỏ là một lỗi cần sửa theo lab (xem `labs/`).
- `SmokeTest` và `ArchitectureRulesTest` xanh ngay từ v0.
- Chạy GUI: `mvn spring-boot:run` → http://localhost:8080 (tài khoản `admin` / `admin123`, một phần của V10).
- Chạy CLI: `../scripts/run-cli.sh starter`.
- Kiến trúc và mô tả từng lỗi: `../labs/00_HuongDan_DeTai_B.md`.
