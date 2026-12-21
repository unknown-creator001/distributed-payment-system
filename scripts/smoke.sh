#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
# Both real processes communicate over HTTP and use independently owned databases.
tmp=$(mktemp -d)
java -jar mock-provider/target/mock-provider-0.0.1-SNAPSHOT.jar >"$tmp/provider.log" 2>&1 & provider=$!
java -jar payment-api/target/payment-api-0.0.1-SNAPSHOT.jar >"$tmp/payment.log" 2>&1 & payment=$!
cleanup(){ code=$?; kill "$provider" "$payment" 2>/dev/null || true; if [ "$code" != 0 ]; then cat "$tmp/"*.log; fi; rm -rf "$tmp"; }
trap cleanup EXIT
for port in 8081 8080; do
  ready=false
  for i in $(seq 1 60); do
    if curl -fsS "http://127.0.0.1:$port/actuator/health" >/dev/null; then ready=true; break; fi
    sleep 1
  done
  [ "$ready" = true ]
done
key="smoke-$(date +%s)-$$"
body='{"amountMinor":1250,"scenario":"AMBIGUOUS_ONCE"}'
status=$(curl -sS -o "$tmp/first.json" -w '%{http_code}' -X POST http://127.0.0.1:8080/api/payments -H "Idempotency-Key: $key" -H 'Content-Type: application/json' -d "$body")
[ "$status" = 202 ]
id=$(python3 -c 'import json,sys; r=json.load(open(sys.argv[1])); assert r["status"]=="PENDING"; print(r["id"])' "$tmp/first.json")
curl -fsS -X POST "http://127.0.0.1:8080/api/payments/$id/reconcile" > "$tmp/reconciled.json"
python3 -c 'import json,sys; r=json.load(open(sys.argv[1])); assert r["status"]=="SUCCEEDED" and r["id"]==sys.argv[2]' "$tmp/reconciled.json" "$id"
status=$(curl -sS -o "$tmp/replay.json" -w '%{http_code}' -X POST http://127.0.0.1:8080/api/payments -H "Idempotency-Key: $key" -H 'Content-Type: application/json' -d "$body")
[ "$status" = 200 ]
python3 -c 'import json,sys; assert json.load(open(sys.argv[1]))["id"]==sys.argv[2]' "$tmp/replay.json" "$id"
echo "PASS: ambiguous result -> reconciliation -> stable replay across two real services"
