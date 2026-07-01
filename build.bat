@echo off
setlocal
echo ============================================================
echo  Tax Filing Management System - Build Script
echo ============================================================

set SRC=src
set OUT=out
set LIB=lib
set MAIN=com.taxsystem.TaxFilingServer

if not exist %OUT% mkdir %OUT%

if not exist %LIB%\mysql-connector-java.jar (
    echo.
    echo  ERROR: MySQL JDBC driver not found!
    echo  Place mysql-connector-java.jar in the lib\ folder.
    echo  Download: https://dev.mysql.com/downloads/connector/j/
    echo.
    pause
    exit /b 1
)

echo.
echo  [1/1] Compiling Java sources...

javac -cp "%LIB%\mysql-connector-java.jar" -d %OUT% -sourcepath %SRC% %SRC%\com\taxsystem\db\DBConnection.java %SRC%\com\taxsystem\model\User.java %SRC%\com\taxsystem\model\Invoice.java %SRC%\com\taxsystem\model\InvoiceItem.java %SRC%\com\taxsystem\model\Client.java %SRC%\com\taxsystem\model\TaxReturn.java %SRC%\com\taxsystem\model\Payment.java %SRC%\com\taxsystem\model\Expense.java %SRC%\com\taxsystem\model\AuditLog.java %SRC%\com\taxsystem\util\JsonUtil.java %SRC%\com\taxsystem\util\SessionManager.java %SRC%\com\taxsystem\util\RequestParser.java %SRC%\com\taxsystem\util\ResponseUtil.java %SRC%\com\taxsystem\dao\UserDAO.java %SRC%\com\taxsystem\dao\ClientDAO.java %SRC%\com\taxsystem\dao\InvoiceDAO.java %SRC%\com\taxsystem\dao\TaxReturnDAO.java %SRC%\com\taxsystem\dao\PaymentDAO.java %SRC%\com\taxsystem\dao\ExpenseDAO.java %SRC%\com\taxsystem\dao\AuditDAO.java %SRC%\com\taxsystem\servlet\BaseHandler.java %SRC%\com\taxsystem\servlet\AuthHandler.java %SRC%\com\taxsystem\servlet\InvoiceHandler.java %SRC%\com\taxsystem\servlet\ClientHandler.java %SRC%\com\taxsystem\servlet\TaxReturnHandler.java %SRC%\com\taxsystem\servlet\PaymentHandler.java %SRC%\com\taxsystem\servlet\ExpenseHandler.java %SRC%\com\taxsystem\servlet\ReportHandler.java %SRC%\com\taxsystem\servlet\UserHandler.java %SRC%\com\taxsystem\servlet\TaxCategoryHandler.java %SRC%\com\taxsystem\TaxFilingServer.java

if %errorlevel% neq 0 (
    echo.
    echo  COMPILATION FAILED. See errors above.
    pause
    exit /b 1
)

echo.
echo  Build successful! Run the server with:  run.bat
echo ============================================================
pause
endlocal
