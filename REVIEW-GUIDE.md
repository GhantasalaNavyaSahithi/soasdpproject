# Review guide

No existing file was changed. Everything below is in new files.

## Import into Spring Tools
1. Unzip. In Spring Tools: **File > Import > Maven > Existing Maven Projects**.
2. Select the `warehouse-backend` folder, tick all 9 projects, Finish.
3. Right-click the projects > **Maven > Update Project** (needs internet the first time).
4. Needs JDK 25, and PostgreSQL on port 5433 with the same databases as before.

## Start order (Boot Dashboard)
eureka-server (9000) > config-server (8888) > auth, product, warehouse, inventory, order,
report-service (8086) > api-gateway (8080). Or run `start-all-review.bat`.
Wait about 30 seconds after the gateway starts so Eureka registration completes.

## What was added, by rubric criterion

### 1. Microservices, discovery, configuration
* `config-server`: central configuration (native mode). `report-service` reads from it.
  Show: http://localhost:8888/report-service/default
* `dev` and `prod` profiles in the five original services and the gateway.
  In Spring Tools: Run Configurations > Spring Boot > Profile.
* Resilient service clients: timeouts, circuit breaker, round-robin; retry on read calls only.

### 2. JWT and security
* Existing: JWT generation, expiry, validation, roles, BCrypt.
* New: logout with token blacklist (`POST /gateway/logout`).
* New: direct calls to service ports are refused (403). Show: http://localhost:8081/api/products
* New: reports limited to ADMIN and MANAGER.
* To switch the direct-access block off: set `INTERNAL_SECURITY_ENABLED=false`.

### 3. Gateway and integration
* Explicit `lb://` routes with retry on GET and timeouts.
* Circuit breaker with 503 fallback, rate limiting (100 requests / 10 s), correlation id + request log.

### 4. Testing
* JUnit 5 + AssertJ unit tests, Spring Boot integration tests, consumer/provider contract tests
  for order > inventory (hand-written, not Spring Cloud Contract).
* `run-tests.bat` (unit + contract) or `run-tests.bat integration` (also PostgreSQL tests, rolled back).
* In Spring Tools: add VM argument `-Dintegration=true` to the JUnit run configuration.
* Coverage: `<module>/target/site/jacoco/index.html`.

### 5. New feature: Reports and low-stock alerts (`report-service`)
| Endpoint (through the gateway) | Result |
|---|---|
| GET /report-service/api/reports/summary | counts, orders by status, revenue |
| GET /report-service/api/reports/low-stock?threshold=10 | products running out |
| GET /report-service/api/reports/warehouse-stock | units and capacity utilisation |

## Demo script (about 8 minutes)
1. Eureka dashboard (http://localhost:9000): all services UP.
2. Import `postman/warehouse-review.postman_collection.json` into Postman and run the collection.
3. Open http://localhost:8081/api/products directly: 403.
4. Stop inventory-service, send "Deliver order": 503 with a clear message. Start it again.
5. Load balancing: duplicate the product-service run configuration, add VM argument
   `-Dserver.port=8091`, start it, and show two instances in Eureka.
6. Run the tests and open a coverage report.

## Not included
* Existing services are not connected to config-server. To connect one, add
  `spring-cloud-starter-config` to its pom and
  `spring.config.import=optional:configserver:http://localhost:8888` to its properties.
* Bean Validation annotations and Swagger (both need pom changes).
* warehouse-service still has no actuator dependency.
* The blacklist, rate limiter and circuit breakers are in memory (single gateway instance).
  The circuit breaker is a small custom class, not Resilience4j.

## Before pushing to GitHub
`application.properties` files contain your real database password and a default JWT secret.
Replace the defaults, or set `DB_PASSWORD` and `JWT_SECRET` as environment variables.
