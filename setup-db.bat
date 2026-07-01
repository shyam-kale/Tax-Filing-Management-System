@echo off
setlocal
echo ============================================================
echo  Tax Filing Management System - Database Setup
echo ============================================================

set MYSQL="C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
set MYSQL_USER=root
set MYSQL_PASS=Root@1234

echo.
echo  [1/3] Creating schema (tables + indexes)...
Get-Content sql\schema.sql | %MYSQL% -u %MYSQL_USER% "-p%MYSQL_PASS%"
echo  Done.

echo  [2/3] Creating stored procedures and triggers...
Get-Content sql\procedures.sql | %MYSQL% -u %MYSQL_USER% "-p%MYSQL_PASS%"
echo  Done.

echo  [3/3] Inserting seed data...
Get-Content sql\seed.sql | %MYSQL% -u %MYSQL_USER% "-p%MYSQL_PASS%"
echo  Done.

echo.
echo ============================================================
echo  Database setup complete!
echo  Open: http://localhost:5000
echo  Login: admin / Admin@123
echo ============================================================
pause
endlocal
