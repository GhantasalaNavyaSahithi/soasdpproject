@echo off
REM Same as start-all.bat, plus config-server and report-service.
cd /d "%~dp0"
start "eureka-server" cmd /k "cd eureka-server && mvn spring-boot:run"
timeout /t 25 /nobreak >nul
start "config-server" cmd /k "cd config-server && mvn spring-boot:run"
timeout /t 20 /nobreak >nul
for %%S in (auth-service product-service warehouse-service inventory-service order-service report-service) do (
  start "%%S" cmd /k "cd %%S && mvn spring-boot:run"
)
timeout /t 40 /nobreak >nul
start "api-gateway" cmd /k "cd api-gateway && mvn spring-boot:run"
echo All started. Gateway: http://localhost:8080  Eureka: http://localhost:9000
