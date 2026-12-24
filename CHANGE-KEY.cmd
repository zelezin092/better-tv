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
echo  Voce abriu este arquivo de dentro do ZIP.
echo  Feche esta janela, clique com o botao direito no ZIP, escolha
echo  "Extrair tudo" e abra este arquivo na pasta nova.
echo.
echo  Abriste este archivo desde dentro del ZIP.
echo  Cierra esta ventana, haz clic derecho en el ZIP, elige
echo  "Extraer todo" y abre este archivo en la carpeta nueva.
echo.
echo  Vous avez ouvert ce fichier depuis le ZIP.
echo  Fermez cette fenetre, faites un clic droit sur le ZIP, choisissez
echo  "Extraire tout" et ouvrez ce fichier dans le nouveau dossier.
echo.
pause
