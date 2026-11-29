@echo off
setlocal
set "BASE=http://localhost:8080/JavaEEwork"

echo === Deployment verification ===
echo [1] login page
curl -s -o nul -w "  status=%%{http_code}\n" "%BASE%/pages/user/login.jsp"

echo [2] health check
curl -s -w "\n  status=%%{http_code}\n" "%BASE%/health.jsp"

echo [3] public booklist action
curl -s -o nul -w "  status=%%{http_code}\n" "%BASE%/booklist_public.action"

endlocal
