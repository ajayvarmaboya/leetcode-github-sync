
#!/usr/bin/env bash

set -euo pipefail

BASE_URL="${1:-http://localhost:9090}"

echo "========================================"
echo "LeetCode GitHub Sync - Smoke Tests"
echo "Base URL: $BASE_URL"
echo "========================================"

check_health() {

    local endpoint="$1"
    local response

    response=$(curl --fail --silent --show-error \
        --max-time 5 "$BASE_URL$endpoint")

    if ! echo "$response" | grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"'; then
        echo "FAIL: $endpoint did not return UP"
        exit 1
    fi

    echo "PASS: $endpoint"
}

check_status() {

    local endpoint="$1"
    local expected="$2"
    local actual

    actual=$(curl --silent --show-error \
        --max-time 5 \
        --output /dev/null \
        --write-out "%{http_code}" \
        "$BASE_URL$endpoint")

    if [ "$actual" != "$expected" ]; then
        echo "FAIL: $endpoint"
        echo "Expected: $expected, Actual: $actual"
        exit 1
    fi

    echo "PASS: $endpoint returned HTTP $expected"
}


# Wait for application startup

echo "Checking application availability..."

READY=false

for attempt in {1..30}; do

    if response=$(curl --fail --silent \
        --max-time 3 \
        "$BASE_URL/actuator/health/readiness") \
        && echo "$response" | grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"'; then

        READY=true
        break
    fi

    echo "Waiting for application... ($attempt/30)"
    sleep 2

done

if [ "$READY" != "true" ]; then
    echo "FAIL: Application did not become ready"
    exit 1
fi


# Test 1: Overall health

check_health "/actuator/health"


# Test 2: Liveness

check_health "/actuator/health/liveness"


# Test 3: Readiness

check_health "/actuator/health/readiness"


# Test 4: Environment endpoint restriction

check_status "/actuator/env" "404"


# Test 5: Configuration endpoint restriction

check_status "/actuator/configprops" "404"


# Test 6: Invalid OAuth request

STATUS=$(curl --silent --show-error \
    --max-time 5 \
    --output /dev/null \
    --write-out "%{http_code}" \
    --request POST \
    --header "Content-Type: application/json" \
    --data '{}' \
    "$BASE_URL/api/auth/github/exchange")

if [ "$STATUS" != "400" ]; then
    echo "FAIL: Invalid OAuth request returned HTTP $STATUS"
    exit 1
fi

echo "PASS: Invalid OAuth request rejected"


echo "========================================"
echo "ALL 6 SMOKE TESTS PASSED"
echo "========================================"
