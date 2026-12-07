@echo off
setlocal EnableDelayedExpansion
where mvn >nul 2>&1
if not errorlevel 1 (
 call mvn %*
 exit /b !errorlevel!
)
if exist "%USERPROFILE%\Tools\apache-maven-3.9.11\bin\mvn.cmd" (
 call "%USERPROFILE%\Tools\apache-maven-3.9.11\bin\mvn.cmd" %*
 exit /b !errorlevel!
)
echo Maven nao encontrado. Instale Maven ou configure PATH.
exit /b 1
