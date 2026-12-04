<#
.SYNOPSIS  Windows: chạy GUI web MiniPay (Spring Boot) — cần JDK 17+ và Maven 3.9+ (mvn).
.EXAMPLE   .\scripts\run-web.ps1 starter
.EXAMPLE   .\scripts\run-web.ps1 starter -AdminPassword 'mat-khau-admin-dai-hon-12'
.NOTES     GUI: http://127.0.0.1:8080. Không đặt mật khẩu admin thì ứng dụng sinh ngẫu nhiên và in một lần trên console.
#>
[CmdletBinding()]
param(
    [Parameter(Position = 0)][ValidateSet('starter')][string]$Tree = 'starter',
    [string]$AdminPassword
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
function Get-JavaMajor([string]$Tool) {
    # "javac 17.0.9" -> 17 ; "javac 1.8.0_402" -> 8 ; "openjdk version "21.0.2"" -> 21
    # PowerShell 5.1: với $ErrorActionPreference='Stop', stderr của lệnh native (java -version in ra stderr) + 2>&1 bị coi là lỗi chặn.
    # Đặt 'Continue' cục bộ trong hàm để chỉ đọc chuỗi phiên bản.
    $ErrorActionPreference = 'Continue'
    $txt = (& $Tool -version 2>&1 | ForEach-Object { "$_" }) -join ' '
    if ($txt -match '(?:version\s+"|javac\s+)(\d+)(?:\.(\d+))?') {
        $m = [int]$Matches[1]
        if ($m -eq 1 -and $Matches[2]) { return [int]$Matches[2] }
        return $m
    }
    return 0
}
function Assert-Jdk17([string[]]$Tools) {
    foreach ($t in $Tools) {
        $cmd = Get-Command $t -ErrorAction SilentlyContinue
        if (-not $cmd) { throw "Không thấy '$t'. Cài JDK 17+: winget install EclipseAdoptium.Temurin.17.JDK (rồi mở lại PowerShell)." }
        $major = Get-JavaMajor $t
        if ($major -lt 17) {
            throw "'$t' ($($cmd.Source)) là Java $major, cần JDK 17 trở lên (mã nguồn dùng record/text block). " +
                  "Cài JDK 17+ rồi đặt JAVA_HOME và đưa %JAVA_HOME%\bin lên đầu PATH; kiểm tra bằng: javac -version"
        }
    }
}
Assert-Jdk17 @('java')
if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
    throw "Không thấy 'mvn'. Cài: winget install Apache.Maven (rồi mở lại PowerShell)."
}
if ($AdminPassword) { $env:MINIPAY_ADMIN_PASSWORD = $AdminPassword }
# Maven chạy trên bản sao trong thư mục tạm toàn ASCII (tránh đường dẫn có dấu tiếng Việt / OneDrive làm Maven lỗi sớm)
$work = Join-Path ([System.IO.Path]::GetTempPath()) "MiniPay_mvn\$Tree"
if (Test-Path -LiteralPath $work) { Remove-Item -LiteralPath $work -Recurse -Force }
New-Item -ItemType Directory -Force -Path $work | Out-Null
Get-ChildItem -LiteralPath (Join-Path $root $Tree) -Force | Where-Object { $_.Name -ne 'target' } |
    Copy-Item -Destination $work -Recurse -Force
# JDK mới (24+) hạn chế JNI mặc định; Maven (jansi) cần quyền native access, nếu không sẽ lỗi sớm "NullPointerException ... logger is null"
if ($env:MAVEN_OPTS -notmatch 'enable-native-access') { $env:MAVEN_OPTS = ("$env:MAVEN_OPTS --enable-native-access=ALL-UNNAMED").Trim() }
$prevEap = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
& mvn -v 2>&1 | ForEach-Object { Write-Host "$_" }   # in phiên bản Maven + Java mà Maven dùng
$ErrorActionPreference = $prevEap
Push-Location $work
try {
    & mvn -q spring-boot:run '-Dspring-boot.run.jvmArguments=-Dfile.encoding=UTF-8'
    exit $LASTEXITCODE
} finally { Pop-Location }
