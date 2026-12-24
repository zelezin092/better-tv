@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "tools\setup.ps1" goto zip
powershell -NoProfile -ExecutionPolicy Bypass -File "tools\setup.ps1" -KeyOnly
echo.
pause
exit /b
:zip
echo.
echo  You opened this file from inside the ZIP.
echo  Close this window, right-click the ZIP, choose
echo  "Extract All" and open this file in the new folder.
echo.
pause
