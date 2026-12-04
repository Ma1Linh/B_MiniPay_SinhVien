# MiniPay — Đề tài B (Java 17, Spring Boot) · Bài tập lớn Kỹ thuật lập trình an toàn (CSE703153)

**Bộ code dành cho sinh viên.** Bạn nhận một ứng dụng ví điện tử nội bộ (MiniPay) có **19 khuyết tật bảo mật cài sẵn (V01–V19)** cùng bộ test đã viết sẵn. Nhiệm vụ: theo từng lab, tìm nguyên nhân gốc, sửa mã, làm cho test chuyển từ **đỏ** sang **xanh**, và nộp bằng chứng + tài liệu.

| Thư mục / tệp | Nội dung |
|---|---|
| `labs/` | Hướng dẫn chung đề tài B (`00_HuongDan_DeTai_B.md`) + Lab 1–8 + Tuần 9–10 (Markdown) — **đọc trước** |
| `starter/` | Mã nguồn v0 **có lỗi cố ý** + toàn bộ test (nhiều test đỏ). Đây là nơi bạn làm việc |
| `starter/docs/`, `starter/evidence/` | Thư mục trống để nộp tài liệu (`requirements.md`, `design.md`, `risk_register.csv`, `triage.csv`…) và bằng chứng trước/sau (`evidence/labN/`) |
| `scripts/` | Linux/macOS: `run-cli.sh`, `run-web.sh`. Windows: `run-cli.ps1`, `run-web.ps1`, `test.ps1` (+ `.bat`) |
| `WINDOWS.md` | Build/run/test trên Windows |
| `CHANGELOG.md` | Thay đổi của gói |

**Hai giao diện, một lõi:** GUI web (Spring MVC + Security + Thymeleaf) và CLI (`MiniPayCli`) dùng chung `service/`, `core/`, `store/`.

## Bắt đầu nhanh
```bash
cd starter
mvn test                          # cần Maven + Internet lần đầu; SmokeTest xanh, nhiều test khác ĐỎ (baseline)
mvn spring-boot:run               # GUI: http://127.0.0.1:8080  (v0: admin / admin123 — một phần của V10)
../scripts/run-cli.sh starter     # CLI, chỉ cần JDK 17+
```
Windows (PowerShell): `.\scripts\test.ps1`, `.\scripts\run-web.ps1`, `.\scripts\run-cli.ps1` — chi tiết ở `WINDOWS.md`.

Tìm các khuyết tật đã gắn thẻ trong mã: `grep -rn "V0\|V1" starter/src/main`.

> **An toàn:** `starter/` chứa lỗi cố ý, **không triển khai ra mạng**. Mọi thử tấn công chỉ thực hiện trên máy của nhóm.
