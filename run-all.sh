#!/bin/bash
set -e
echo "=== AuthZEN POC — Starting all services ==="

cd "$(dirname "$0")"

echo "[1/8] Building shared library..."
mvn install -pl shared -q

echo "[2/8] Starting pip-service (8083) and pap-service (8082)..."
mvn spring-boot:run -pl pip-service &
mvn spring-boot:run -pl pap-service &

echo "Waiting 15s for pip + pap to be ready..."
sleep 15

echo "[3/8] Starting pdp-service (8081) and ssf-service (8084)..."
mvn spring-boot:run -pl pdp-service &
mvn spring-boot:run -pl ssf-service &

echo "Waiting 15s for pdp + ssf to be ready..."
sleep 15

echo "[4/8] Starting api-gateway (8080)..."
mvn spring-boot:run -pl api-gateway &

echo "Waiting 15s for api-gateway to be ready (JWKS endpoint needed by downstream)..."
sleep 15

echo "[5/8] Starting order-service (8085) and inventory-service (8086)..."
mvn spring-boot:run -pl order-service &
mvn spring-boot:run -pl inventory-service &

echo ""
echo "=== All services started! ==="
echo "  Dashboard:  http://localhost:8080/dashboard"
echo "  PIP H2:     http://localhost:8083/h2-console"
echo "  PAP H2:     http://localhost:8082/h2-console"
echo ""
echo "Run ./test-scenarios.sh to execute all demo flows."
echo "Press Ctrl+C to stop all services."
wait
