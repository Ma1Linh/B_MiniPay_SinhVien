@echo off
rem Chạy test.ps1 mà không cần đổi ExecutionPolicy (ví dụ: scripts\test.bat starter)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0test.ps1" %*
exit /b %ERRORLEVEL%
