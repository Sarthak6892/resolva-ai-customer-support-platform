# Resolva — Operational Runbook

## 1. Prerequisites
- **Java 21** (Eclipse Temurin recommended)
- **Maven 3.9+**
- **Node.js 20+ / npm** (for Development Mode frontend)
- **Docker Desktop** with Docker Compose v2
- **Groq API Key** (free tier at https://console.groq.com)
- At least **4–6 GB free RAM** for PostgreSQL, Kafka, and Ollama (`nomic-embed-text`)

---

## 2. Port Matrix

| Component | Container Name | Host Port | Internal Port |
|---|---|---|---|
| Frontend (Dev / Docker) | `resolva-web` | `5173` (dev) / `3000` (Docker) | `80` (Nginx) |
| API Gateway | `resolva-api-gateway` | `8080` | `8080` |
| Auth Service | `resolva-auth-service` | `8081` | `8081` |
| Support Service | `resolva-support-service` | `8082` | `8082` |
| Knowledge & AI Service | `resolva-knowledge-ai-service` | `8083` | `8083` |
| Notification Service | `resolva-notification-service` | `8084` | `8084` |
| PostgreSQL (`pgvector`) | `resolva-postgres` | `5432` | `5432` |
| Apache Kafka (KRaft) | `resolva-kafka` | `9092` | `29092` |
| Ollama | `resolva-ollama` | `11434` | `11434` |

---

## 3. Environment Variables (`.env`)

Copy `.env.example` to `.env` in `resolva/` before starting:

```powershell
Copy-Item .env.example .env
```

| Variable | Purpose | Default / Example |
|---|---|---|
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | PostgreSQL credentials | `resolva` / change in `.env` |
| `JWT_SECRET` | HS256 signing key (min 32 bytes!) | Random 32+ char string |
| `JWT_ISSUER` | Expected JWT `iss` claim | `https://auth.resolva.io` |
| `JWT_EXPIRATION_SECONDS` | Token lifetime | `3600` |
| `APP_SEED_ENABLED` | Seed demo users, orders, tickets | `true` |
| `GROQ_API_KEY` | Groq API secret (never commit) | `gsk_...` |
| `GROQ_BASE_URL` | OpenAI-compatible Groq URL | `https://api.groq.com/openai/v1` |
| `GROQ_CHAT_MODEL` | Active Groq model with tool calling | `llama-3.3-70b-versatile` |
| `OLLAMA_BASE_URL` | Ollama base URL | `http://localhost:11434` |
| `OLLAMA_EMBEDDING_MODEL` | Local embedding model | `nomic-embed-text` |
| `EMBEDDING_DIMENSIONS` | pgvector dimension size | `768` |
| `RAG_TOP_K` / `RAG_SIMILARITY_THRESHOLD` | Retrieval tuning | `5` / `0.35` |
| `CORS_ALLOWED_ORIGINS` | Allowed browser origins | `http://localhost:5173,http://localhost:3000` |

---

## 4. Containerized Mode (Full Stack in Docker)

```powershell
# 1. Start infrastructure + all 6 app containers
docker compose -f docker/docker-compose.yml --env-file .env --profile apps up -d --build

# 2. Pull the embedding model inside resolva-ollama (first time only)
docker exec -it resolva-ollama ollama pull nomic-embed-text

# 3. Verify all containers are healthy
docker compose -f docker/docker-compose.yml --profile apps ps
```

Open the web app at `http://localhost:3000`.

---

## 5. Development Mode (Infra in Docker, Apps Locally)

```powershell
# 1. Start PostgreSQL, Kafka, and Ollama only
docker compose -f docker/docker-compose.yml --env-file .env up -d

# 2. Pull nomic-embed-text
docker exec -it resolva-ollama ollama pull nomic-embed-text

# 3. Start each backend service (separate terminals, from resolva/)
mvn -pl auth-service spring-boot:run
mvn -pl support-service spring-boot:run
mvn -pl notification-service spring-boot:run
mvn -pl knowledge-ai-service spring-boot:run
mvn -pl api-gateway spring-boot:run

# 4. Start frontend
cd frontend
npm install
npm run dev
```

Open the web app at `http://localhost:5173`.

---

## 6. Database & Kafka Verification

```powershell
# Verify all 4 isolated databases exist
docker exec -it resolva-postgres psql -U resolva -d postgres -c "\l"

# Verify pgvector extension & vector_store table in resolva_knowledge_db
docker exec -it resolva-postgres psql -U resolva -d resolva_knowledge_db -c "\dx" -c "SELECT count(*) FROM vector_store;"

# Verify Kafka topic exists
docker exec -it resolva-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# Tail live ticket events
docker exec -it resolva-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic resolva.ticket.events --from-beginning
```

---

## 7. Smoke Tests (PowerShell & curl)

### PowerShell
```powershell
# Health probes
8080,8081,8082,8083,8084 | ForEach-Object {
  Invoke-RestMethod "http://localhost:$_/actuator/health"
}

# Login as customer
$login = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" `
  -ContentType "application/json" `
  -Body '{"email":"customer@resolva.io","password":"Customer@123"}'
$token = $login.accessToken

# List customer orders
Invoke-RestMethod -Uri "http://localhost:8080/api/orders" `
  -Headers @{ Authorization = "Bearer $token" }
```

### curl (Bash / macOS / Linux)
```bash
curl -s http://localhost:8080/actuator/health
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"customer@resolva.io","password":"Customer@123"}' | jq -r '.accessToken')
curl -s http://localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
```

---

## 8. End-to-End Verification Workflows (All 8)

1. **Authentication**: Register a new customer → confirm `CUSTOMER` role → login as `customer@resolva.io` → access `/api/users/me` → confirm `401` without JWT and `403` calling `/api/users`.
2. **Ticket Management**: Customer creates ticket → Admin assigns `agent@resolva.io` (`status=ASSIGNED`) → Agent updates status to `IN_PROGRESS` / `RESOLVED` and replies.
3. **Kafka Communication**: Creating/assigning/updating a ticket emits an event on `resolva.ticket.events` → `notification-service` logs `NOTIFICATION | event=...` and displays it on `/notifications`.
4. **Document Ingestion**: Login as `admin@resolva.io` → upload `sample-docs/refund-policy.txt`, `delivery-policy.txt`, `account-and-support-faq.txt` as `PUBLIC`, and `internal-agent-escalation-guide.txt` as `INTERNAL` → confirm status `PROCESSED` and `chunkCount >= 1`.
5. **RAG & Scope Isolation**: As `customer@resolva.io`, ask *"What is your refund policy?"* → grounded answer with `refund-policy.txt` citation. Ask *"What is the internal courtesy credit limit?"* → controlled insufficient-information answer (blocked by `accessScope == 'PUBLIC'`).
6. **AI Tool Calling**: As `customer@resolva.io`, ask *"Where is my order ORD-1001?"* → assistant invokes `getOrderStatus` and reports `SHIPPED` / ETA.
7. **Conversation Management**: Continue a chat across 2 messages → refresh page → reopen conversation from sidebar → confirm another user cannot fetch/delete that conversation ID (`403`).
8. **Full Application Health**: Verify all 5 `/actuator/health` endpoints return `UP`, gateway routes all `/api/**` prefixes, and Docker Compose `--profile apps` starts cleanly with `resolva-web` on port `3000`.

---

## 9. Monitoring, Logs, Backup & Reset

```powershell
# View service logs
docker logs -f resolva-knowledge-ai-service
docker logs -f resolva-notification-service

# Backup a database
docker exec resolva-postgres pg_dump -U resolva resolva_support_db > backup_support.sql

# Stop stack (keep data volumes)
docker compose -f docker/docker-compose.yml --profile apps down

# Full clean reset (DESTROYS local DB, Kafka, Ollama, and upload volumes!)
docker compose -f docker/docker-compose.yml --profile apps down -v
```

---

## 10. Troubleshooting Matrix

| Symptom | Likely Cause | Fix |
|---|---|---|
| Service fails startup: `JWT secret must be at least 32 bytes` | Short `JWT_SECRET` | Set a 32+ character value in `.env` |
| `503 SERVICE_UNAVAILABLE` from gateway | Downstream service stopped/starting | Check `docker ps` and service `/actuator/health` |
| Document status `FAILED` on upload | Ollama not running or model missing | Run `docker exec -it resolva-ollama ollama pull nomic-embed-text` |
| AI answers "temporarily unavailable" | Invalid/missing `GROQ_API_KEY` or rate limit | Set valid `GROQ_API_KEY` in `.env` and restart `knowledge-ai-service` |
| Flyway schema validation error | Old DB table mismatch | Reset dev DB volume (`down -v`) and restart |
| CORS error in browser | Unlisted origin | Add origin to `CORS_ALLOWED_ORIGINS` in `.env` |
| Notifications empty after ticket creation | Kafka still booting | Check `resolva-kafka` health and `resolva-notification-service` logs |
