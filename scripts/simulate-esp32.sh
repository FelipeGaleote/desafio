#!/usr/bin/env bash
# Simulates a scale's ESP32: creates the necessary cadastros via the API, opens a
# transport transaction, sends weight readings every 100ms (noisy, then converging)
# and finally confirms that exactly one weighing was persisted.
#
# Usage: BASE_URL=http://localhost:8080 ./scripts/simulate-esp32.sh
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
API="$BASE_URL/api/v1"

json_get() {
  python -c "import sys,json;print(json.load(sys.stdin)$1)"
}

echo "==> Creating branch"
BRANCH_ID=$(curl -sf -X POST "$API/branches" -H "Content-Type: application/json" \
  -d '{"name":"Branch Sorriso","code":"FS01","city":"Sorriso","state":"MT"}' | json_get "['id']")
echo "BRANCH_ID=$BRANCH_ID"

echo "==> Creating grain type"
GRAIN_TYPE_ID=$(curl -sf -X POST "$API/grain-types" -H "Content-Type: application/json" \
  -d '{"name":"Soybean","code":"SOY","costPerTon":1500.00}' | json_get "['id']")
echo "GRAIN_TYPE_ID=$GRAIN_TYPE_ID"

echo "==> Creating truck"
TRUCK_ID=$(curl -sf -X POST "$API/trucks" -H "Content-Type: application/json" \
  -d '{"plate":"ABC1D23","model":"Volvo FH","tareTons":15}' | json_get "['id']")
echo "TRUCK_ID=$TRUCK_ID"

echo "==> Creating scale (BAL-001)"
SCALE_RESP=$(curl -sf -X POST "$API/scales" -H "Content-Type: application/json" \
  -d "{\"id\":\"BAL-001\",\"branchId\":\"$BRANCH_ID\",\"description\":\"Dock 1 scale\",\"tareTons\":0}")
API_KEY=$(echo "$SCALE_RESP" | json_get "['apiKey']")
echo "API_KEY=$API_KEY"

echo "==> Opening transport transaction"
TRANSACTION_ID=$(curl -sf -X POST "$API/transport-transactions" -H "Content-Type: application/json" \
  -d "{\"truckId\":\"$TRUCK_ID\",\"grainTypeId\":\"$GRAIN_TYPE_ID\",\"branchId\":\"$BRANCH_ID\"}" | json_get "['id']")
echo "TRANSACTION_ID=$TRANSACTION_ID"

echo "==> Simulating ESP32: readings every 100ms (noise converging to 18540kg)"
READINGS=(18000 18410 17950 18540 18540 18540 18540 18540 18540 18540 18540 18540 18540)
for w in "${READINGS[@]}"; do
  curl -s -o /dev/null -w "%{http_code} " -X POST "$API/ingest/weighings" \
    -H "X-Scale-Api-Key: $API_KEY" -H "Content-Type: application/json" \
    -d "{\"id\":\"BAL-001\",\"plate\":\"ABC1D23\",\"weight\":$w}"
  sleep 0.1
done
echo

echo "==> Simulating ESP32: retries after stabilization (should be ignored)"
for _ in 1 2 3; do
  curl -s -o /dev/null -w "%{http_code} " -X POST "$API/ingest/weighings" \
    -H "X-Scale-Api-Key: $API_KEY" -H "Content-Type: application/json" \
    -d '{"id":"BAL-001","plate":"ABC1D23","weight":18540}'
done
echo

echo "==> Simulating truck leaving the scale"
curl -s -o /dev/null -w "%{http_code}\n" -X POST "$API/ingest/weighings" \
  -H "X-Scale-Api-Key: $API_KEY" -H "Content-Type: application/json" \
  -d '{"id":"BAL-001","plate":"ABC1D23","weight":10}'

echo "==> Checking persisted weighing"
WEIGHINGS=$(curl -sf "$API/weighings?truckId=$TRUCK_ID")
TOTAL=$(echo "$WEIGHINGS" | json_get "['totalElements']")
echo "Total weighings for the truck: $TOTAL (expected: 1)"
echo "$WEIGHINGS" | python -m json.tool

echo "==> Branch potential profits report"
curl -sf "$API/reports/potential-profits?branchId=$BRANCH_ID" | python -m json.tool

if [ "$TOTAL" != "1" ]; then
  echo "FAILURE: expected exactly 1 weighing, but found $TOTAL" >&2
  exit 1
fi

echo "==> OK: stabilization and idempotency flow validated successfully."
