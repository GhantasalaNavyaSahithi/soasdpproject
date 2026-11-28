@echo off
REM Starts Eureka first, then every service, then the gateway (Windows).
cd /d "%~dp0"
start "eureka-server" cmd /k "cd eureka-server && mvn spring-boot:run"
timeout /t 25 /nobreak >nul
for %%S in (auth-service product-service warehouse-service inventory-service order-service) do (
  start "%%S" cmd /k "cd %%S && mvn spring-boot:run"
)
timeout /t 30 /nobreak >nul
start "api-gateway" cmd /k "cd api-gateway && mvn spring-boot:run"
echo All started. Gateway: http://localhost:8080  Eureka: http://localhost:9000
