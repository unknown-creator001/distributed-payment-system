# Simulated payment API

Do not use actual financial or personal data. amountMinor represents fictional tokens.

    curl -i -X POST http://localhost:8080/api/payments \
      -H 'Idempotency-Key: demo-1' -H 'Content-Type: application/json' \
      -d '{"amountMinor":1250,"scenario":"AMBIGUOUS_ONCE"}'

Expect 202 and PENDING (the provider committed but intentionally returned 503). Use returned UUID:
    curl -i -X POST http://localhost:8080/api/payments/PAYMENT_ID/reconcile
    curl -i http://localhost:8080/api/payments/PAYMENT_ID

Expect 200 and SUCCEEDED. Repeat the original POST: same ID, 200, no second provider charge. Same key with a different amount/scenario: 409. New key with DECLINE: 201 and DECLINED. New key with APPROVE: 201 and SUCCEEDED. Invalid amount/header: 400.

Inspect separate databases:
    docker compose exec postgres psql -U learner -d payments -c 'select id,amount_minor,status from payments'
    docker compose exec postgres psql -U learner -d provider -c 'select payment_id,amount_minor,status from charges'
