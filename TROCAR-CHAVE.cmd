@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "tools\setup.ps1" goto zip
powershell -NoProfile -ExecutionPolicy Bypass -File "tools\setup.ps1" -KeyOnly -Portuguese
echo.
pause
exit /b
:zip
echo.
echo  Voce abriu este arquivo de dentro do ZIP.
echo  Feche esta janela, clique com o botao direito no ZIP, escolha
echo  "Extrair tudo" e abra este arquivo na pasta nova.
echo.
pause
