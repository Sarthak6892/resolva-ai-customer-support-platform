# Resolva

**AI-Powered Customer Support and Business Operations Platform**

A microservices-based customer support platform built with **Java 21**, **Spring Boot 3.4.5**, **Spring Cloud 2024.0.1**, **Spring AI 1.0.0 GA**, **PostgreSQL (`pgvector`)**, **Apache Kafka (KRaft)**, **Ollama (`nomic-embed-text`)**, **Groq (Meta Llama)**, and **React 18**.

---

## Key Features
- Stateless **HS256 JWT** authentication & RBAC (`ADMIN`, `SUPPORT_AGENT`, `CUSTOMER`)
- Reactive **Spring Cloud Gateway** with correlation IDs, single CORS source, and unified JSON `503` errors
- **Support Ticket Lifecycle** (create, assign, status transitions, threaded messages, strict ownership checks)
- **Simulated Order Tracking** (`ORD-1001` – `ORD-1004` seeded idempotently)
- **Event-Driven Notifications** over Apache Kafka (`resolva.ticket.events`, idempotent consumption)
- **Knowledge Base & Ingestion** (PDF/TXT up to 10 MB, overlapping chunking, vector reprocess/delete)
- **Grounded RAG Engine** (`pgvector` HNSW cosine similarity, `PUBLIC`/`INTERNAL` access scoping, source citations, prompt-injection delimiters)
- **Authorized Read-Only AI Tool Calling** (`getOrderStatus`, `getOrderDetails`, `getTicketStatus`, `getCustomerTickets` forwarding caller JWT)
- **AI Ticket Classification & Agent Co-Pilot** (enum-validated recommendations + reply drafting)
- **React 18 + Redux Toolkit Dashboard** with conversation history and ticket workspace

---

## Architecture

```text
React Frontend (5173 dev / 3000 Docker Nginx)
                 |
         API Gateway (:8080)
     /        |          |         \
Auth (:8081) Support (:8082) Knowledge/AI (:8083) Notification (:8084)
     |            |              |        |   \          |
auth_db      support_db    knowledge_db  Groq Ollama  notification_db
                  |         (pgvector)                  ^
                  +----> Kafka (resolva.ticket.events) -+
```

Detailed diagrams and specs: [HLD](docs/hld.md) · [LLD](docs/lld.md) · [API Reference](docs/api-reference.md) · [Runbook](docs/runbook.md)

---

## Technology Stack
- **Backend**: Java 21, Spring Boot 3.4.5, Spring Cloud Gateway, Spring Security OAuth2 Resource Server, Spring Data JPA, Hibernate, Flyway, Spring Kafka, Bean Validation, Lombok, Springdoc OpenAPI 2.8.6, Actuator
- **AI & Vector**: Spring AI 1.0.0 GA, Groq OpenAI-compatible API (`llama-3.3-70b-versatile`), Ollama (`nomic-embed-text`, 768-dim), PostgreSQL `pgvector` (HNSW, cosine distance)
- **Frontend**: React 18.3.1, Vite 6.0.7, Redux Toolkit 2.5.1, React Router 6.28.2, Axios 1.7.9
- **Infrastructure**: Docker Compose v2, `pgvector/pgvector:pg16`, `apache/kafka:3.9.0` (KRaft), `ollama/ollama:latest`, Nginx 1.27

---

## Project Structure

```text
resolva/
├── api-gateway/           # Spring Cloud Gateway (WebFlux, port 8080)
├── auth-service/          # Auth, JWT issuance & users (port 8081)
├── support-service/       # Tickets, messages, orders & Kafka producer (port 8082)
├── knowledge-ai-service/  # Documents, RAG, pgvector, AI chat & tools (port 8083)
├── notification-service/  # Kafka consumer & notifications (port 8084)
├── frontend/              # React 18 SPA (resolva-web)
├── docker/                # docker-compose.yml & init/01-init-databases.sql
├── sample-docs/           # Public & internal sample policy TXT files
├── docs/                  # hld.md, lld.md, api-reference.md, runbook.md
├── .env.example
└── pom.xml
```

---

## Quick Start

### 1. Configure Environment
```powershell
Copy-Item .env.example .env
# Edit .env and set GROQ_API_KEY and a strong 32+ char JWT_SECRET
```

### 2. Full Stack (Docker Compose `--profile apps`)
```powershell
docker compose -f docker/docker-compose.yml --env-file .env --profile apps up -d --build
docker exec -it resolva-ollama ollama pull nomic-embed-text
```
Open `http://localhost:3000`.

### 3. Development Mode (Infra in Docker, Apps Locally)
```powershell
docker compose -f docker/docker-compose.yml --env-file .env up -d
docker exec -it resolva-ollama ollama pull nomic-embed-text
```
Run each Spring Boot service via `mvn -pl <service> spring-boot:run` and start `frontend/` via `npm install && npm run dev` (`http://localhost:5173`).

---

## Demo Accounts (`APP_SEED_ENABLED=true`)
| Role | Email | Password |
|---|---|---|
| `ADMIN` | `admin@resolva.io` | `Admin@123` |
| `SUPPORT_AGENT` | `agent@resolva.io` | `Agent@123` |
| `CUSTOMER` | `customer@resolva.io` | `Customer@123` |

Seeded orders for `customer@resolva.io`: `ORD-1001` (`SHIPPED`, $129.99), `ORD-1002` (`DELIVERED`, $49.50), `ORD-1003` (`PROCESSING`, $299.00), `ORD-1004` (`CANCELLED`, $74.25).

---

## Testing
Unit tests are mocked (no live Groq API, PostgreSQL, or Kafka required):
```bash
mvn test
```

## Security Note
For prototype simplicity, the frontend stores JWTs in `sessionStorage` + Redux Toolkit (cleared on tab close; `localStorage` is not used). For production, migrate to `HttpOnly; Secure; SameSite=Strict` cookies across the gateway.

## Limitations & Future Enhancements
- Free-tier Groq rate limits apply; model availability may change over time.
- Ollama `nomic-embed-text` must be pulled locally for embeddings (768 dimensions).
- AI responses can be inaccurate; always verify policy-sensitive replies.
- Out of scope for v1: Redis, Kubernetes, Prometheus/Grafana, distributed tracing, Kafka Streams, Schema Registry, Saga/Outbox, real payments/refunds, OCR/DOCX, fine-tuning, multi-agent orchestration.
