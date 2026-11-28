#!/usr/bin/env bash
# Starts Eureka first, then every service, then the gateway (Linux/macOS/Git Bash).
# Requires JDK 25, Maven and PostgreSQL (see README.md). Logs go to ./logs
cd "$(dirname "$0")" || exit 1
mkdir -p logs

start() {
  echo "Starting $1 ..."
  (cd "$1" && mvn -q spring-boot:run > "../logs/$1.log" 2>&1 &)
}

start eureka-server
sleep 25
for s in auth-service product-service warehouse-service inventory-service order-service; do
  start "$s"
done
sleep 30
start api-gateway
echo "All started. Gateway: http://localhost:8080  Eureka: http://localhost:9000"
