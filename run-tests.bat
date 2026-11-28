@echo off
REM Usage: run-tests.bat              unit + contract tests
REM        run-tests.bat integration  also database integration tests (PostgreSQL must be running)
cd /d "%~dp0"
set FLAG=
if "%1"=="integration" set FLAG=-Dintegration=true
for %%S in (eureka-server config-server api-gateway auth-service product-service warehouse-service inventory-service order-service report-service) do (
  echo ===== %%S
  pushd %%S
  call mvn -q org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.14:report %FLAG%
  if errorlevel 1 (popd & echo FAILED in %%S & exit /b 1)
  popd
)
echo All tests passed. Coverage reports: ^<module^>\target\site\jacoco\index.html
