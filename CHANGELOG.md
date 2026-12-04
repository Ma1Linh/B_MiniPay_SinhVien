# Lịch sử thay đổi (bản sinh viên)

## 2.0.3-sv — bản dành cho sinh viên
- Gói chỉ gồm `labs/`, `starter/`, `scripts/`, `WINDOWS.md`; đã loại bỏ lời giải, tài liệu mẫu của giảng viên, LaTeX và PDF.
- Các script (`run-cli`, `run-web`, `test`) mặc định chạy trên `starter/`.
- Thêm thư mục trống `starter/docs/` và `starter/evidence/` để nộp bài.

## Lịch sử hạ tầng (kế thừa từ 2.0.x)
- `test.ps1`, `run-web.ps1`: chạy Maven trên bản sao trong `%TEMP%\MiniPay_mvn` (đường dẫn ASCII), in `mvn -v`, tự thêm `MAVEN_OPTS=--enable-native-access=ALL-UNNAMED`.
- `.mvn/jvm.config`: `--enable-native-access=ALL-UNNAMED`, `-Dfile.encoding=UTF-8`.
- `run-cli.ps1`: kiểm tra JDK ≥ 17, biên dịch trong thư mục tạm ASCII, ghi `javac.log`.
- `.gitattributes` chuẩn hóa xuống dòng (`.sh` LF, `.bat`/`.ps1` CRLF).
