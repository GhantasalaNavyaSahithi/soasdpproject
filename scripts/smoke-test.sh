#!/usr/bin/env bash
# End-to-end smoke test through the API gateway (http://localhost:8080).
# Start Eureka, all services and the gateway first (see README.md).
# Usage: ./scripts/smoke-test.sh            (BASE=http://host:port to override)

BASE="${BASE:-http://localhost:8080}"
TMP="$(mktemp)"
PASS=0
FAIL=0

# req METHOD PATH TOKEN [JSON_BODY]  -> sets CODE and BODY
req() {
  local method="$1" path="$2" token="$3" data="$4"
  local args=(-s -o "$TMP" -w "%{http_code}" -X "$method" "$BASE$path")
  [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
  [ -n "$data" ] && args+=(-H "Content-Type: application/json" -d "$data")
  CODE="$(curl "${args[@]}")"
  BODY="$(cat "$TMP")"
}

check() { # check "description" expected_code
  if [ "$CODE" = "$2" ]; then
    echo "  PASS  $1 ($CODE)"; PASS=$((PASS+1))
  else
    echo "  FAIL  $1 (expected $2, got $CODE) $BODY"; FAIL=$((FAIL+1))
  fi
}

contains() { # contains "description" "text"
  if echo "$BODY" | grep -q "$2"; then
    echo "  PASS  $1"; PASS=$((PASS+1))
  else
    echo "  FAIL  $1 (missing: $2) $BODY"; FAIL=$((FAIL+1))
  fi
}

json_id()    { echo "$BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2; }
json_token() { echo "$BODY" | grep -o '"token":"[^"]*"' | head -1 | cut -d'"' -f4; }

SKU="SMOKE-$(date +%s)"

echo "== Security"
req GET /product-service/api/products "";                           check "no token is rejected" 401
req GET /product-service/api/products "not-a-token";                check "garbage token is rejected" 401
req POST /auth-service/api/auth/login "" '{"username":"admin","password":"wrong"}'
check "wrong password is rejected" 401
req POST /auth-service/api/auth/login "" '{"username":"admin","password":"admin123"}'
check "admin login" 200; ADMIN="$(json_token)"
req POST /auth-service/api/auth/login "" '{"username":"user","password":"user123"}'
check "user login" 200; USER="$(json_token)"

echo "== Role-based access"
req POST /product-service/api/products "$USER" "{\"name\":\"X\",\"sku\":\"$SKU-U\",\"price\":1}"
check "USER cannot create a product" 403
req GET /auth-service/api/auth/users "$USER";   check "USER cannot list users" 403
req GET /auth-service/api/auth/users "$ADMIN";  check "ADMIN can list users" 200
if echo "$BODY" | grep -qi password; then
  echo "  FAIL  user list leaks password field"; FAIL=$((FAIL+1))
else
  echo "  PASS  user list does not expose passwords"; PASS=$((PASS+1))
fi

echo "== Warehouses / products (validation)"
req POST /warehouse-service/api/warehouses "$ADMIN" '{"name":"Smoke WH","location":"Vijayawada","capacity":1000}'
check "create warehouse" 201; WH="$(json_id)"
req POST /warehouse-service/api/warehouses "$ADMIN" '{"name":"","location":"X","capacity":1}'
check "blank warehouse name rejected" 400
req POST /product-service/api/products "$ADMIN" "{\"name\":\"Smoke Item\",\"sku\":\"$SKU\",\"category\":\"Test\",\"price\":25.5,\"stock\":0}"
check "create product" 201; PR="$(json_id)"
req POST /product-service/api/products "$ADMIN" "{\"name\":\"Dup\",\"sku\":\"$SKU\",\"price\":1}"
check "duplicate SKU rejected" 409
req POST /product-service/api/products "$ADMIN" '{"name":" ","sku":"Z","price":1}'
check "blank product name rejected" 400
req POST /product-service/api/products "$ADMIN" '{"name":"A","sku":"Q","price":-5}'
check "negative price rejected" 400
req GET /product-service/api/products/99999999 "$ADMIN"
check "unknown product returns 404" 404

echo "== Inventory and orders (service-to-service via Eureka)"
req POST /inventory-service/api/inventory "$ADMIN" "{\"productId\":$PR,\"warehouseId\":$WH,\"quantity\":20}"
check "create inventory (20 units)" 201; INV="$(json_id)"
req GET "/inventory-service/api/inventory/product/$PR" "$ADMIN"
check "inventory -> product-service lookup" 200
req GET "/inventory-service/api/inventory/warehouse/$WH" "$ADMIN"
check "inventory -> warehouse-service lookup" 200
req POST /order-service/api/orders "$USER" "{\"customer\":\"Asha\",\"productId\":$PR,\"warehouseId\":$WH,\"quantity\":5,\"totalPrice\":127.5,\"status\":\"Pending\"}"
check "USER creates a pending order" 201; ORD="$(json_id)"
req POST /order-service/api/orders "$USER" "{\"customer\":\"\",\"productId\":$PR,\"warehouseId\":$WH,\"quantity\":5}"
check "order without customer rejected" 400
req PUT "/order-service/api/orders/$ORD" "$USER" "{\"customer\":\"Asha\",\"productId\":$PR,\"warehouseId\":$WH,\"quantity\":5,\"totalPrice\":127.5,\"status\":\"Delivered\"}"
check "order marked Delivered" 200
req GET "/inventory-service/api/inventory/$INV" "$ADMIN"
check "read inventory" 200
contains "stock decreased from 20 to 15" '"quantity":15'
req POST /order-service/api/orders "$USER" "{\"customer\":\"Big\",\"productId\":$PR,\"warehouseId\":$WH,\"quantity\":500,\"totalPrice\":1,\"status\":\"Delivered\"}"
check "order exceeding stock rejected" 400
req GET "/inventory-service/api/inventory/$INV" "$ADMIN"
contains "stock unchanged after failed order" '"quantity":15'
req DELETE "/order-service/api/orders/$ORD" "$USER"
check "USER cannot delete orders" 403

echo "== Clean up"
req DELETE "/order-service/api/orders/$ORD" "$ADMIN";           check "ADMIN deletes order" 204
req DELETE "/inventory-service/api/inventory/$INV" "$ADMIN";    check "delete inventory" 204
req DELETE "/product-service/api/products/$PR" "$ADMIN";        check "delete product" 204
req DELETE "/warehouse-service/api/warehouses/$WH" "$ADMIN";    check "delete warehouse" 204

rm -f "$TMP"
echo
echo "Result: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
