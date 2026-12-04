# MiniPay — Build / Run / Test trên Windows (bản sinh viên)

Áp dụng cho Windows 10/11 (x64), PowerShell 5.1 hoặc 7. Mọi lệnh chạy từ thư mục gốc của bộ code (`MiniPay_B`).

## 1. Cài đặt một lần

| Cần | Cài bằng | Dùng cho |
|---|---|---|
| JDK 17+ (Temurin) | `winget install EclipseAdoptium.Temurin.17.JDK` | CLI (`javac`/`java`), Maven, web |
| Maven 3.9+ | `winget install Apache.Maven` (hoặc `choco install maven`, `scoop install maven`) | test, GUI web, SpotBugs |
| Git (tùy chọn) | `winget install Git.Git` | — |

Mở lại PowerShell sau khi cài, rồi kiểm tra: `java -version`, `javac -version`, `mvn -v`. Nếu `winget` không nhận mã gói, dùng `winget search temurin` / `winget search maven` để tra lại mã hiện hành. Bộ code **không kèm Maven Wrapper** (`mvnw`).

## 2. Bắt đầu nhanh

```powershell
.\scripts\run-cli.ps1 starter                # CLI, chỉ cần JDK (không cần Maven, không cần Internet)
.\scripts\test.ps1 starter                   # mvn test (cần Maven + Internet lần đầu)
.\scripts\test.ps1 starter -Only Lab3InputTest   # chỉ một lớp test
.\scripts\test.ps1 starter -Verify           # mvn verify (có SpotBugs + JaCoCo sau khi nhóm cấu hình ở Lab 7–8)
.\scripts\run-web.ps1 starter                # GUI: http://127.0.0.1:8080 (v0: admin/admin123)
.\scripts\run-web.ps1 starter -AdminPassword 'mat-khau-admin-dai-hon-12'   # sau khi nhóm sửa V10 (Lab 5)
```
Mỗi script `.ps1` có bản `.bat` cùng tên (ví dụ `scripts\run-cli.bat starter`). Nếu PowerShell chặn script: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`, hoặc dùng `.bat`, hoặc `powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\run-cli.ps1 starter`.

### CLI với kho H2 (dữ liệu được lưu)
Không có H2 trên classpath thì CLI dùng kho trong bộ nhớ (mất dữ liệu khi thoát). Để dùng H2, trỏ tới tệp jar:
```powershell
# Sau khi chạy mvn một lần, jar nằm trong kho Maven cục bộ (kiểm tra đúng số phiên bản):
$env:H2_JAR = "$env:USERPROFILE\.m2\repository\com\h2database\h2\2.2.224\h2-2.2.224.jar"
.\scripts\run-cli.ps1 starter --store h2 --db .\data\minipay
```
Tham số sau tên cây (`--store`, `--db`) được chuyển nguyên cho `MiniPayCli`.

### Cổng và mật khẩu
- Cổng 8080 bị chiếm: `$env:SERVER_PORT = "8081"` rồi chạy `run-web.ps1` (Spring đọc biến môi trường `SERVER_PORT`).
- Không đặt `-AdminPassword` thì ứng dụng sinh mật khẩu admin ngẫu nhiên và in **một lần** trên console.
- `dependency-check` cần khóa NVD: `$env:NVD_API_KEY = "..."` rồi `mvn -B org.owasp:dependency-check-maven:check` (trong thư mục `starter`).

## 3. Làm thủ công

```powershell
cd starter
mvn -B test
mvn -B verify
$env:MINIPAY_ADMIN_PASSWORD = "mat-khau-admin-dai-hon-12"
mvn spring-boot:run
```
Trong `cmd.exe`: `set MINIPAY_ADMIN_PASSWORD=mat-khau-admin-dai-hon-12`. Trong PowerShell hãy đặt tham số `-D...` trong dấu nháy: `mvn "-Dtest=Lab3InputTest" test`.

## 4. Khác biệt so với Linux và cách xử lý

| Chủ đề | Linux/macOS (`.sh`) | Windows (v2.0.0) |
|---|---|---|
| Script CLI | `scripts/run-cli.sh` (dùng `find`, classpath `:`) | `run-cli.ps1`: liệt kê nguồn bằng PowerShell, ghi vào *argfile* (tránh giới hạn độ dài dòng lệnh), classpath `;` qua `PathSeparator` |
| Mã hóa | Mặc định UTF-8 | JDK 17 trên Windows mặc định theo mã trang ANSI. Script dùng `javac -encoding UTF-8`, `java -Dfile.encoding=UTF-8` và đặt console UTF-8; `.mvn/jvm.config` đặt `-Dfile.encoding=UTF-8` cho JVM của Maven |
| Mã nguồn | — | Không dùng API riêng của POSIX (đã rà soát); đường dẫn dùng `Path.of`; lớp lõi không phụ thuộc dấu phân cách |
| Quyền tệp | Dựa vào quyền Unix/umask | Tệp xuất/sao lưu (`exports\`, `data\`) kế thừa ACL của thư mục cha. Đặt dữ liệu ở thư mục chỉ riêng bạn truy cập được (ví dụ dưới `%LOCALAPPDATA%`) |
| Xuống dòng | LF | `.gitattributes` chuẩn hóa (`.sh` luôn LF, `.bat`/`.ps1` CRLF); tránh `core.autocrlf=true` làm hỏng script `.sh`/mẫu |
| Maven | `mvn` | Không có `mvnw`; cài Maven như mục 1 |

## 5. Sự cố thường gặp

| Triệu chứng | Nguyên nhân / cách xử lý |
|---|---|
| `Không thấy 'javac'` | Chỉ cài JRE; cài JDK (Temurin 17). Mở lại PowerShell |
| `javac lỗi, mã 1` / `class, interface, or enum expected` / `records are not supported` | `javac` trong `PATH` là JDK cũ (8/11). Script nay tự báo phiên bản; cài Temurin 17, đặt `JAVA_HOME` và đưa `%JAVA_HOME%\bin` lên đầu `PATH`, rồi kiểm tra `javac -version` (phải ≥ 17) |
| `mvn` không nhận | Chưa có Maven trong `PATH`; mở lại PowerShell sau `winget install Apache.Maven` |
| Tiếng Việt hiển thị `?`/lỗi font | Dùng Windows Terminal; script đã đặt UTF-8; thử `chcp 65001` |
| `Address already in use` | Đổi cổng bằng `SERVER_PORT` |
| Lỗi tải thư viện Maven | Cần Internet/proxy: cấu hình `%USERPROFILE%\.m2\settings.xml` |
| Đường dẫn dài > 260 ký tự | Đặt bộ code ở thư mục ngắn (`C:\src\MiniPay_B`) hoặc bật LongPathsEnabled |

## 6. Trạng thái kiểm chứng của bản Windows (trung thực)

| Nội dung | Trạng thái |
|---|---|
| Kiểm tra phiên bản JDK trong script: với JDK 11 báo lỗi rõ ràng (đã tái hiện lỗi `javac` mã 1 trên JDK 11); đường dẫn có khoảng trắng chạy được | **Đã chạy** (PowerShell 7 trên Linux) |
| Lõi + CLI biên dịch bằng `javac` (JDK 17) và chạy một phiên CLI qua `run-cli.ps1` (PowerShell 7 trên Linux: đăng ký, `whoami`, thoát) | **Đã chạy** |
| Cú pháp `run-cli.ps1`, `run-web.ps1`, `test.ps1` | **Đã kiểm** (trình phân tích PowerShell 7) |
| `mvn test` / `verify` / `spring-boot:run`, H2, test web, SpotBugs, dependency-check | **Chưa chạy** (môi trường soạn bộ không tải được thư viện Maven) |
| Chạy trên Windows thật (kể cả `winget`, `javac` đọc *argfile*, console UTF-8) | **Chưa chạy** — môi trường soạn bộ không có Windows |

Mã Java không đổi so với 1.0.0 (chỉ đổi phiên bản trong `pom.xml`), nên kết quả test không thay đổi do bản này; phần mới là script, tài liệu, cấu hình encoding và CI.
