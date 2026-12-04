<#
.SYNOPSIS  Windows: biên dịch và chạy CLI MiniPay chỉ với JDK 17+ (không cần Maven).
.DESCRIPTION
  Biên dịch toàn bộ mã nguồn trừ gói web/ bằng javac (-encoding UTF-8), rồi chạy vn.phenikaa.minipay.cli.MiniPayCli.
  Có H2: đặt $env:H2_JAR = 'C:\duong\dan\h2-2.x.jar' để dùng kho H2; không có thì dùng kho trong bộ nhớ.
.EXAMPLE   .\scripts\run-cli.ps1 starter
.EXAMPLE   .\scripts\run-cli.ps1 starter --store h2 --db .\data\minipay
#>
[CmdletBinding()]
param(
    [Parameter(Position = 0)][ValidateSet('starter')][string]$Tree = 'starter',
    [Parameter(ValueFromRemainingArguments = $true)][string[]]$CliArgs = @()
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
Assert-Jdk17 @('javac', 'java')
# In ra javac/java thực sự được dùng (và mọi bản javac khác trong PATH) để dễ phát hiện lẫn JDK cũ
Get-Command javac -All -ErrorAction SilentlyContinue | ForEach-Object { Write-Host ("javac trong PATH: {0}  (Java {1})" -f $_.Source, (Get-JavaMajor $_.Source)) }
if ($env:OS -eq 'Windows_NT') {
    try {   # tiếng Việt/ký tự Unicode hiển thị đúng trong console
        $utf8 = New-Object System.Text.UTF8Encoding($false)
        [Console]::OutputEncoding = $utf8
        [Console]::InputEncoding = $utf8
    } catch { Write-Verbose "Không đặt được mã hóa console: $_" }
}
# Biên dịch trong thư mục tạm toàn ký tự ASCII (tránh đường dẫn có dấu tiếng Việt / OneDrive làm javac lỗi)
$work = Join-Path ([System.IO.Path]::GetTempPath()) "MiniPay_build\$Tree"
if (Test-Path -LiteralPath $work) { Remove-Item -LiteralPath $work -Recurse -Force }
$out = Join-Path $work 'classes'
$stage = Join-Path $work 'src'
New-Item -ItemType Directory -Force -Path $out, $stage | Out-Null
$srcRoot = Join-Path $root "$Tree/src/main/java"
Copy-Item -Path (Join-Path $srcRoot '*') -Destination $stage -Recurse -Force
$stagePrefix = (Resolve-Path -LiteralPath $stage).Path
$files = Get-ChildItem -LiteralPath $stage -Recurse -Filter '*.java' |
    Where-Object { $_.FullName.Substring($stagePrefix.Length) -notmatch '[\\/]web[\\/]' } | ForEach-Object { $_.FullName }
if (-not $files) { throw "Không tìm thấy tệp .java nào trong $srcRoot" }
# argfile: tránh giới hạn độ dài dòng lệnh của Windows; đường dẫn đặt trong ngoặc kép, dùng '/'
$argFile = Join-Path $work 'sources.txt'
[System.IO.File]::WriteAllLines($argFile, [string[]]($files | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' }), (New-Object System.Text.UTF8Encoding($false)))
# Bắt toàn bộ đầu ra của javac để luôn hiện nguyên văn lỗi (Windows PowerShell 5.1 coi stderr là lỗi nếu để 'Stop')
$prevEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
$javacLog = & javac -encoding UTF-8 -d $out "@$argFile" 2>&1 | ForEach-Object { "$_" }
$javacCode = $LASTEXITCODE
$ErrorActionPreference = $prevEap
if ($javacLog) { $javacLog | ForEach-Object { Write-Host $_ } }
if ($javacCode -ne 0) {
    $logFile = Join-Path $work 'javac.log'
    [System.IO.File]::WriteAllLines($logFile, [string[]]@($javacLog), (New-Object System.Text.UTF8Encoding($false)))
    throw ("javac lỗi (mã $javacCode). javac: $((Get-Command javac).Source) — Java $(Get-JavaMajor 'javac'). Nhật ký đầy đủ: $logFile`n" + (($javacLog | Select-Object -First 15) -join "`n"))
}
$cp = $out
if ($env:H2_JAR) { $cp = $out + [System.IO.Path]::PathSeparator + $env:H2_JAR }
$jopts = @('-Dfile.encoding=UTF-8', '-Dsun.stdout.encoding=UTF-8', '-Dsun.stderr.encoding=UTF-8', '-Dstdout.encoding=UTF-8', '-Dstderr.encoding=UTF-8')
& java @jopts -cp $cp vn.phenikaa.minipay.cli.MiniPayCli @CliArgs
exit $LASTEXITCODE
