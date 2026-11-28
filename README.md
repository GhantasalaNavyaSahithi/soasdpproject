# Warehouse Management – Backend (Spring Boot microservices)

| Module | Port | Database | Purpose |
|---|---|---|---|
| eureka-server | 9000 | – | Service discovery |
| api-gateway | 8080 | – | Single entry point, JWT validation, role checks, CORS |
| auth-service | 8084 | auth_db | Register / login, issues JWT |
| product-service | 8081 | product_db | Product catalogue |
| inventory-service | 8082 | inventory_db | Stock per product/warehouse |
| order-service | 8083 | order_db | Orders (updates inventory) |
| warehouse-service | 8085 | warehouse_db | Warehouses |

## Prerequisites
* JDK 25 (the poms target Java 25) and Maven 3.9+
* PostgreSQL on **localhost:5433** with empty databases:
  `auth_db`, `product_db`, `inventory_db`, `order_db`, `warehouse_db`
  (user `postgres`; tables are created automatically)

## Run
1. Start `eureka-server`, then `auth-service`, `product-service`, `warehouse-service`,
   `inventory-service`, `order-service`, and finally `api-gateway`
   (`mvn spring-boot:run` in each folder, or run `start-all.bat` / `./start-all.sh`).
2. Check http://localhost:9000 – all services must be listed as UP.
3. Run the end-to-end check: `./scripts/smoke-test.sh`

## Configuration (environment variables, all optional)
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (per process), `EUREKA_URL`,
`JWT_SECRET` (**must be identical for auth-service and api-gateway**, min. 32 characters).
Defaults match the original local setup. Change `JWT_SECRET` and the DB password for any real deployment.

## Security model
* Everything except `POST /auth-service/api/auth/login` and `/register` needs `Authorization: Bearer <jwt>` (401 otherwise).
* Roles are stored in the token and checked at the gateway (403 otherwise):

| Action | USER | MANAGER | ADMIN |
|---|:-:|:-:|:-:|
| Read products / warehouses / inventory / orders | ✔ | ✔ | ✔ |
| Create & update orders | ✔ | ✔ | ✔ |
| Delete orders | ✘ | ✔ | ✔ |
| Create / update / delete products, warehouses, inventory | ✘ | ✔ | ✔ |
| List users (`/auth-service/api/auth/users`) | ✘ | ✘ | ✔ |

* Self-registration always creates a `USER`. Seeded demo accounts:
  `admin/admin123`, `manager/manager123`, `user/user123`.
* Gateway forwards the verified identity as `X-Auth-User` / `X-Auth-Role`.

## Order → inventory rule
When an order reaches **Delivered** or **Completed**, order-service calls
inventory-service (through Eureka, `http://inventory-service`) to decrease stock.
If stock is insufficient the call fails with 400 and the order is rolled back.
Allowed statuses: Pending, Processing, Shipped, Delivered, Completed, Cancelled.

## Errors
All services return `{"timestamp","status","error","message"}` with proper codes:
400 validation, 401 unauthenticated, 403 forbidden, 404 not found, 409 conflict, 503 dependency down.

## Tests
`mvn test` in each module (no database or Eureka needed – unit tests use mocks / standalone MockMvc):
* auth-service: JWT util, auth service, controller
* api-gateway: JWT util, filter (401/403/forwarding, role matrix)
* product / warehouse / inventory / order: service rules + controller status codes
