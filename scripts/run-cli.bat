@echo off
rem Chạy run-cli.ps1 mà không cần đổi ExecutionPolicy (ví dụ: scripts\run-cli.bat starter)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-cli.ps1" %*
exit /b %ERRORLEVEL%
