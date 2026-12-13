@echo off
REM Runs BOTH test suites and saves the real results into docs\test-report\ (the "test report" deliverable).
REM Usage (from the repository root):  tools\generate-test-report.cmd
setlocal
set "ROOT=%~dp0.."
set "OUT=%ROOT%\docs\test-report"
if not exist "%OUT%" mkdir "%OUT%"

echo.
echo === Backend: JUnit 5 + Mockito + Spring integration tests + JaCoCo coverage ===
pushd "%ROOT%\backend"
call mvn test > "%OUT%\backend-test-output.txt" 2>&1
set BACKEND_EXIT=%ERRORLEVEL%
if exist target\surefire-reports xcopy /e /i /y /q target\surefire-reports "%OUT%\backend-surefire-reports" >nul
if exist target\site\jacoco xcopy /e /i /y /q target\site\jacoco "%OUT%\backend-coverage" >nul
popd

echo.
echo === Frontend: Vitest + React Testing Library ===
pushd "%ROOT%\frontend"
call npm test > "%OUT%\frontend-test-output.txt" 2>&1
set FRONTEND_EXIT=%ERRORLEVEL%
call npx vitest run --coverage > "%OUT%\frontend-coverage-output.txt" 2>&1
popd

echo Test report generated on %DATE% %TIME% > "%OUT%\SUMMARY.txt"
echo Backend exit code: %BACKEND_EXIT% (0 = all tests passed) >> "%OUT%\SUMMARY.txt"
echo Frontend exit code: %FRONTEND_EXIT% (0 = all tests passed) >> "%OUT%\SUMMARY.txt"
echo. >> "%OUT%\SUMMARY.txt"
echo --- Backend result lines --- >> "%OUT%\SUMMARY.txt"
findstr /C:"Tests run:" "%OUT%\backend-test-output.txt" >> "%OUT%\SUMMARY.txt"
echo. >> "%OUT%\SUMMARY.txt"
echo --- Frontend result lines --- >> "%OUT%\SUMMARY.txt"
findstr /C:"Test Files" /C:"Tests " "%OUT%\frontend-test-output.txt" >> "%OUT%\SUMMARY.txt"

type "%OUT%\SUMMARY.txt"
echo.
echo Full output and coverage reports are in docs\test-report\
endlocal
