# WalletFlow

WalletFlow is a Java 21 and Spring Boot 4.2 backend for wallet top-ups and transfers. The wallet service commits balance changes and an outbox record together. The transaction service builds a ledger and one-minute summaries asynchronously. A successful HTTP response can arrive before the ledger updates.

## Run locally

Choose the commands for your shell at each step. Run all commands from the repository root after cloning.

| Platform | Shell | Container runtime |
|---|---|---|
| Linux | Bash or Zsh | Docker Engine with Compose v2 |
| macOS | Zsh or Bash | Docker Desktop with Linux containers |
| Windows | PowerShell | Docker Desktop with Linux containers |

Install Git and OpenSSL. Docker supplies Java and Maven for building the images. Install JDK 21 on the host only if you plan to run the [Maven tests](#tests).

### 1. Clone and configure

**Linux and macOS**

```bash
git clone https://github.com/mrizkyy46/wallet-flow.git
cd wallet-flow
[ -e .env ] || cp .env.example .env
```

**Windows**

```powershell
git clone https://github.com/mrizkyy46/wallet-flow.git
Set-Location wallet-flow
if (!(Test-Path .env)) { Copy-Item .env.example .env }
```

In **.env**, replace POSTGRES_USER, POSTGRES_PASSWORD and REDIS_PASSWORD with local values. Keep wallet_db and transaction_db as the database names. Compose overrides the host addresses inside the network. On an existing PostgreSQL volume, keep the original credentials. The initialization script runs only on an empty volume.

### 2. Prepare JWT keys

Generate a key pair for a fresh checkout. If you already have a pair, reuse it. If one file is missing, restore the pair before continuing.

**Linux and macOS**

```bash
(
  set -e
  umask 077
  mkdir -p keys
  if [ ! -e keys/private.pem ] && [ ! -e keys/public.pem ]; then
    openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem
    openssl pkey -in keys/private.pem -pubout -out keys/public.pem
    chmod 644 keys/public.pem
  fi
  if [ ! -s keys/private.pem ] || [ ! -s keys/public.pem ]; then
    echo "Restore the missing JWT key before starting Compose." >&2
    exit 1
  fi
)
```

**Windows**

```powershell
New-Item -ItemType Directory -Force keys | Out-Null
if (!(Test-Path keys/private.pem) -and !(Test-Path keys/public.pem)) {
    openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem
    if ($LASTEXITCODE -ne 0) { throw "Key generation failed" }
    openssl pkey -in keys/private.pem -pubout -out keys/public.pem
    if ($LASTEXITCODE -ne 0) { throw "Public key export failed" }
}
if (!(Test-Path keys/private.pem -PathType Leaf) -or !(Test-Path keys/public.pem -PathType Leaf)) {
    throw "Missing JWT key file"
}
```

### 3. Build and start

**Linux and macOS**

```bash
docker compose config --quiet && docker compose build
```

Check the mounted files as the application's own user. If either check fails, follow [Troubleshooting](#troubleshooting-and-shutdown) before starting the services.

```bash
docker compose run --rm --no-deps --entrypoint sh wallet-service -c 'test -r /keys/private.pem && test -r /keys/public.pem' && echo "Wallet keys readable"
docker compose run --rm --no-deps --entrypoint sh transaction-service -c 'test -r /keys/public.pem' && echo "Transaction key readable"
```

Once both checks pass, start the stack.

```bash
docker compose up -d
docker compose ps -a
```

**Windows**

```powershell
docker compose config --quiet
if ($LASTEXITCODE -ne 0) { throw "Check Compose configuration" }
docker compose up -d --build
docker compose ps -a
```

### 4. Verify startup

Wait for both Spring applications to start. Check both endpoints for **UP**.

**Linux and macOS**

```bash
curl -fsS http://localhost:8080/actuator/health
curl -fsS http://localhost:8081/actuator/health
```

**Windows**

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
Invoke-RestMethod http://localhost:8081/actuator/health
```

| Service | Swagger UI | Responsibility |
|---|---|---|
| wallet-service | [Port 8080](http://localhost:8080/swagger-ui/index.html) | Authentication, wallet balances and transfers |
| transaction-service | [Port 8081](http://localhost:8081/swagger-ui/index.html) | Event processing and summaries. Swagger exposes management endpoints |

## Demo in Swagger

1. Register two accounts with POST /api/v1/auth/register. Use different emails and save the second account's data.walletId.
2. Log in as the first user with POST /api/v1/auth/login. Paste data.accessToken into **Authorize** without the Bearer prefix.
3. Call POST /api/v1/wallets/top-up with a fresh Idempotency-Key. Generate a key with `openssl rand -hex 16` on Linux or macOS. In PowerShell use `[guid]::NewGuid().ToString()`.

```json
{"amount":100000,"description":"Demo deposit"}
```

4. Call POST /api/v1/wallets/transfer with a different key. Replace the placeholder with the second wallet's UUID.

```json
{"destinationWalletId":"<receiver-wallet-uuid>","amount":30000,"description":"Demo transfer"}
```

5. Repeat the identical transfer with the same key. Expect the original transaction ID. Change the amount with that key to get HTTP 409. Use a fresh key and amount 80000 to get HTTP 422 for insufficient funds.
6. Check GET /api/v1/wallets/me/balance for each account with its own token. Starting from zero, the sender has 70000 and the receiver has 30000.
7. Call POST /api/v1/auth/logout and retry GET /api/v1/auth/me with the revoked token. Expect HTTP 401.

## Architecture

```mermaid
flowchart LR
    C[Client] --> W[Wallet service]
    W -->|Atomic write| D[(wallet_db)]
    W -->|Revoked JWT IDs| R[(Redis)]
    D -->|Pending events| P[Outbox publisher]
    P --> K[Kafka completed topic]
    K --> L[Ledger consumer]
    K --> S[Kafka Streams]
    S --> Q[Kafka summary topic]
    Q --> A[Summary consumer]
    A --> T[(transaction_db)]
    L --> T
```

PostgreSQL 19 hosts two databases. Each service owns its Flyway migrations. Kafka uses kafka:29092 inside Compose and localhost:9092 on the host by default. The default topics are wallet.transaction.completed and wallet.transaction.summary.

### Data model

```mermaid
erDiagram
    USERS ||--o| WALLETS : owns
    WALLETS ||--o{ TRANSACTIONS : initiates
    WALLETS o|--o{ TRANSACTIONS : receives
    TRANSACTIONS ||--o{ OUTBOX_EVENTS : produces
    PROCESSED_EVENTS ||--o{ TRANSACTION_ENTRIES : records
    TRANSACTION_SUMMARIES {
        timestamp window_start
        timestamp window_end
        string transaction_type
        bigint total_transactions
        decimal total_amount
    }
```

The first four tables belong to wallet_db. The other three belong to transaction_db. Wallet and transaction IDs cross the service boundary in event payloads. Summaries are keyed by window start and transaction type.

## Implementation guide

| Topic | Where to look |
|---|---|
| Spring IoC and Java Streams | TransactionService injects a list of strategies and collects them into an immutable map keyed by transaction type. |
| Concurrency | WalletRepository locks wallets in ID order. TransactionService checks the idempotency key within the database transaction. |
| Native PostgreSQL | OutboxRepository uses FOR UPDATE SKIP LOCKED. ProcessedEventRepository deduplicates with ON CONFLICT. TransactionSummaryRepository updates a window only when the incoming count increases. |
| Kafka Streams | TransactionStream aggregates by transaction type over one-minute windows with a 24-hour grace period. |
| Redis and JWT | TokenBlacklistService stores revocations with a TTL based on token expiry plus 60 seconds. Balances are read from PostgreSQL. |
| Containers | The shared Dockerfile uses a Maven build stage and a non-root Java runtime. Only wallet-service mounts the private key. |

Run this query in transaction_db after the demo. Windows may include earlier activity and a demo can span multiple minutes.

```sql
SELECT window_start, window_end, transaction_type,
       total_transactions, total_amount
FROM transaction_summaries
ORDER BY window_start DESC, transaction_type
LIMIT 10;
```

## Tests

Docker packaging skips test execution. Use local demo infrastructure only. Create wallet_test_db once from a SQL client connected to the postgres database as the configured owner.

```sql
CREATE DATABASE wallet_test_db;
```

From the repository root, run the wallet suite and the isolated Kafka Streams topology tests. The wallet integration suite persists test fixtures and mocks OutboxService. The topology tests run without a live Kafka broker. Use the Swagger demo and SQL query above to check actual event delivery.

**Linux and macOS**

Use the Maven wrappers through sh so that the scripts work even when the executable bit is missing.

```bash
(cd wallet-service && sh ./mvnw clean test -Dspring.profiles.active=test)
(cd transaction-service && sh ./mvnw -Dtest=TransactionStreamTest test)
```

**Windows**

```powershell
Push-Location wallet-service
try {
    .\mvnw.cmd clean test "-Dspring.profiles.active=test"
    if ($LASTEXITCODE -ne 0) { throw "Wallet tests failed" }
} finally { Pop-Location }
Push-Location transaction-service
try {
    .\mvnw.cmd "-Dtest=TransactionStreamTest" test
    if ($LASTEXITCODE -ne 0) { throw "Topology tests failed" }
} finally { Pop-Location }
```

## Troubleshooting and shutdown

**JWT file permissions on Linux.** On a standard rootful Docker Engine without user namespace remapping, check the numeric user ID of the image. If it differs from your user ID, grant that user read access to the private key using the Linux ACL tool. Keep the private key out of Git and do not make it world-readable.

```bash
app_uid=$(docker compose run --rm -T --no-deps --entrypoint id wallet-service -u) &&
  setfacl -m "u:${app_uid}:r" keys/private.pem
```

Repeat both key checks. On rootless Docker or hosts using user namespace remapping, check the mapped host UID before changing permissions. On macOS, check that Docker Desktop can access the repository directory and that both key files are regular files.

**Common issues**

- If a service restarts, inspect `docker compose logs --tail=150 wallet-service transaction-service`. Check .env and both PEM files before rebuilding.
- If ports 8080 or 8081 are occupied, stop local IDE instances first.
- If Swagger fails, check /v3/api-docs on the same port and verify that the container was rebuilt after dependency changes.
- Run `docker compose down` to stop the demo and retain named volumes. Keep .env and private keys out of Git.

This local assessment uses HTTP and a single Kafka broker. Use synthetic data only.

