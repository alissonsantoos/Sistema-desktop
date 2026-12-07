@echo off
cd /d "%~dp0"
call "%~dp0maven-local.bat" clean package
if errorlevel 1 exit /b 1
if not exist dist mkdir dist
copy /Y target\beautiful-studio.jar dist\beautiful-studio.jar
jpackage --type exe --name BeautifulStudio --input dist --main-jar beautiful-studio.jar --main-class br.com.beautifulstudio.Main --app-version 2.2.0 --icon beautiful-studio.ico --win-shortcut --win-menu --win-per-user-install --dest instalador
if errorlevel 1 exit /b 1
