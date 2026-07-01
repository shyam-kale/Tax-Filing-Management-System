# ============================================================
#  Tax Filing Management System - Database Setup (PowerShell)
# ============================================================

$mysql    = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
$user     = "root"
$pass     = "Root@1234"
$base     = $PSScriptRoot

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  Tax Filing Management System - Database Setup" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan

function Run-SQL($file, $label) {
    Write-Host ""
    Write-Host "  $label..." -ForegroundColor Yellow
    $content = Get-Content "$base\sql\$file" -Raw
    $content | & $mysql -u $user "-p$pass" 2>&1 | Where-Object { $_ -notmatch "Warning" } | Write-Host
    Write-Host "  Done." -ForegroundColor Green
}

Run-SQL "schema.sql"     "[1/3] Creating schema (tables + indexes)"
Run-SQL "procedures.sql" "[2/3] Creating stored procedures and triggers"
Run-SQL "seed.sql"       "[3/3] Inserting seed data"

Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  Database setup complete!" -ForegroundColor Green
Write-Host ""
Write-Host "  Default credentials:"
Write-Host "    Admin       : admin       / Admin@123"
Write-Host "    Accountant  : accountant1 / Acc@1234"
Write-Host "    Manager     : manager1    / Mgr@1234"
Write-Host ""
Write-Host "  Run the app: .\run.bat"
Write-Host "  Open:        http://localhost:5000"
Write-Host "============================================================" -ForegroundColor Cyan
