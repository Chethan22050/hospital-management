@echo off
cd /d "%~dp0"
title MEDICARE - Smart Healthcare Management System
echo Starting MEDICARE Smart Healthcare Management System...

set "MYSQL_BIN=%USERPROFILE%\.tools\mysql-extract\PFiles64\MySQL\MySQL Server 8.4\bin"
set "MYSQL_DATA=%USERPROFILE%\.tools\mysql-data"

netstat -an | findstr ":3306 " | findstr "LISTENING" >nul
if errorlevel 1 (
    if exist "%MYSQL_BIN%\mysqld.exe" (
        echo Starting local MySQL 8.4 server on port 3306...
        start "MEDICARE MySQL Server" /min "%MYSQL_BIN%\mysqld.exe" --datadir="%MYSQL_DATA%" --port=3306
        timeout /t 4 /nobreak >nul
    ) else (
        echo Note: Ensure MySQL is running on localhost:3306 before signing in.
    )
)

if not exist "target\medicare-hms-1.0.0.jar" (
    echo Building application JAR first...
    call "%USERPROFILE%\.tools\apache-maven-3.9.16\bin\mvn.cmd" package -DskipTests
    if errorlevel 1 (
        echo Build failed.
        pause
        exit /b 1
    )
)

java -jar "target\medicare-hms-1.0.0.jar"
if errorlevel 1 pause
