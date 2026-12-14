@echo off
setlocal
cd /d "%~dp0"
if not exist "build\classes" mkdir "build\classes"
javac --release 17 -encoding UTF-8 -sourcepath "src\main\java" -d "build\classes" "src\main\java\gym\Main.java"
if errorlevel 1 exit /b %errorlevel%
java -cp "build\classes" gym.Main %*
exit /b %errorlevel%
