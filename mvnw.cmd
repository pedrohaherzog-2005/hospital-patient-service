@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0.mvn\wrapper\bootstrap.ps1"
if errorlevel 1 exit /b 1
call "%USERPROFILE%\.m2\hospital-maven\apache-maven-3.9.9\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
