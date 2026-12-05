@echo off
echo Running Tuntun Automated Test Suite...
set FAILED=0

for %%f in (examples\hello.tun examples\stress_test.tun examples\real_world.tun examples\algorithms.tun examples\data_structures.tun examples\stdlib_test.tun examples\security_test.tun) do (
    echo [TEST] %%f
    java -jar tuntun.jar check "%%f"
    if %errorlevel% neq 0 set FAILED=1
    java -jar tuntun.jar run "%%f" >nul
    if %errorlevel% neq 0 set FAILED=1
)

if %FAILED% equ 0 (
    echo ALL TESTS PASSED!
    exit /b 0
) else (
    echo SOME TESTS FAILED!
    exit /b 1
)
