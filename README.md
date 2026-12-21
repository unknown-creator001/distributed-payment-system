# Distributed Payment Simulator

Project 9 · Learn distributed failure handling, durable idempotency, orchestration, state transitions and reconciliation across two HTTP services. All payments are fictional integer tokens.

## Starter branch

Implement the TODOs in the supplied service or processing classes. Tests compile but intentionally fail until implemented.

## Learning workflow

The **main** branch contains the tested reference. The **starter** branch contains commented TODOs in key business methods. Read LEARNING.md and API.md before implementing. Make your own branch from starter, work milestone by milestone, and consult main only after attempting the task. Starter tests are expected to fail until implemented.

Requirements: Java 17+, Maven 3.9 recommended, Git, Docker with Compose v2. These projects use Spring Boot 4.0.10 and real local infrastructure. Docker downloads images; Maven downloads dependencies on first run.

    git clone https://github.com/unknown-creator001/distributed-payment-system.git
    cd distributed-payment-system
    git switch starter
    git switch -c my-learning

    docker compose up -d --wait
    mvn verify

In terminal 1: mvn -pl mock-provider spring-boot:run
In terminal 2: mvn -pl payment-api spring-boot:run

Provider runs at 8081, API at 8080. Alternatively, after mvn verify run bash scripts/smoke.sh (both apps must be stopped first). Use API.md. Each service owns a separate PostgreSQL database on the local instance.

Run mvn verify to compile, integrate-test and package. Run main to inspect the reference. GitHub Actions verifies main and compiles starter. Stop containers when finished (down -v deletes local test data).

## Boundaries

This is strictly a simulated payment workflow. No real money, PAN/card numbers, account credentials, payment network or live gateway; no financial data. Local demo has no auth, PCI controls, ledger, refunds or regulatory compliance. It is not a production payment processor.

This is an educational, localhost-only project. Use synthetic data and never expose it publicly with demo credentials. Do not mistake the reference for a deployed production service.
