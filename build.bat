@echo off
cd /d "%~dp0"
call "%~dp0maven-local.bat" clean package
if errorlevel 1 exit /b 1
java -jar target\beautiful-studio.jar
