@echo off
setlocal
echo ============================================================
echo  Tax Filing Management System - Starting Server
echo ============================================================

set OUT=out
set LIB=lib
set MAIN=com.taxsystem.TaxFilingServer

if not exist %OUT%\com\taxsystem\TaxFilingServer.class (
    echo  Classes not found. Running build first...
    call build.bat
    if %errorlevel% neq 0 (
        echo Build failed. Exiting.
        pause
        exit /b 1
    )
)

echo.
echo  Server starting at http://localhost:5000
echo  Open your browser at: http://localhost:5000
echo  Press Ctrl+C to stop.
echo.
java -cp "%OUT%;%LIB%\mysql-connector-java.jar" %MAIN%
pause
endlocal
