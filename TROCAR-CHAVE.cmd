@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "ferramentas\assistente.ps1" goto zip
powershell -NoProfile -ExecutionPolicy Bypass -File "ferramentas\assistente.ps1" -SoChave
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
