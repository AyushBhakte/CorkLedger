@echo off
cd /d "%~dp0"
echo Start the backend first with start-backend.bat, then continue.
pause
node tests\smoke-test.mjs
echo.
node tests\load-test.mjs 25 30
pause
