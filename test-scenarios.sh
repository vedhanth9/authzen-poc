#!/bin/bash
BASE="http://localhost:8080"
echo "=== AuthZEN POC Test Scenarios ==="
echo ""

echo "--- Creating sessions ---"
ALICE_SESSION=$(curl -s -X POST "$BASE/gateway/admin/sessions" \
  -H "Content-Type: application/json" \
  -d '{"userId":"alice"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['sessionId'])")
echo "Alice session: $ALICE_SESSION"

BOB_SESSION=$(curl -s -X POST "$BASE/gateway/admin/sessions" \
  -H "Content-Type: application/json" \
  -d '{"userId":"bob"}' | python3 -c "import sys,json; print(json.load(sys.stdin)['sessionId'])")
echo "Bob session: $BOB_SESSION"

echo ""
echo "--- FLOW A: Alice creates order (should ALLOW → 201) ---"
curl -s -X POST "$BASE/gateway/orders" \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -H "X-Session-Id: $ALICE_SESSION" \
  -d '{"item":"laptop","quantity":1}' | python3 -m json.tool

echo ""
echo "--- FLOW B: Bob creates order (should DENY → 403 — analyst cannot create) ---"
curl -s -X POST "$BASE/gateway/orders" \
  -H "Content-Type: application/json" \
  -H "X-User-Id: bob" \
  -H "X-Session-Id: $BOB_SESSION" \
  -d '{"item":"laptop","quantity":1}' | python3 -m json.tool

echo ""
echo "--- FLOW B2: Bob reads orders (should ALLOW → 200 — analysts can read) ---"
curl -s -X GET "$BASE/gateway/orders" \
  -H "X-User-Id: bob" \
  -H "X-Session-Id: $BOB_SESSION" | python3 -m json.tool

echo ""
echo "--- FLOW E: Charlie (suspended) tries anything (should DENY → 403) ---"
curl -s -X GET "$BASE/gateway/orders" \
  -H "X-User-Id: charlie" \
  -H "X-Session-Id: sess-charlie" | python3 -m json.tool

echo ""
echo "--- FLOW C: Revoking Alice's session via CAEP ---"
curl -s -X POST "$BASE/gateway/admin/revoke" \
  -H "Content-Type: application/json" \
  -d "{\"userId\":\"alice\",\"reason\":\"Suspicious activity detected\"}" | python3 -m json.tool

echo "Waiting 1 second for CAEP event propagation..."
sleep 1

echo ""
echo "--- FLOW C continued: Alice tries again after revocation (should DENY → 403) ---"
curl -s -X POST "$BASE/gateway/orders" \
  -H "Content-Type: application/json" \
  -H "X-User-Id: alice" \
  -H "X-Session-Id: $ALICE_SESSION" \
  -d '{"item":"monitor","quantity":1}' | python3 -m json.tool

echo ""
echo "--- FLOW D: TraT tamper detection (modify token payload, send directly to order-service) ---"
echo "Getting a valid TraT first by checking gateway request log..."
TRAT=$(curl -s "$BASE/gateway/requests" | python3 -c "
import sys,json
logs = json.load(sys.stdin)
for l in logs:
    if l.get('tratToken'):
        print(l['tratToken'])
        break
" 2>/dev/null || echo "no-trat")
echo "TraT preview: $TRAT"
echo "(Flow D requires manual Base64 payload tampering — see README for instructions)"

echo ""
echo "=== All scenarios complete. Open $BASE/dashboard to see the live dashboard. ==="
