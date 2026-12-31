# Resolva — High-Level Design (HLD)

## 1. Executive Summary
**Resolva** is a microservices-based, AI-powered customer support and business operations platform built with Java 21, Spring Boot 3.4.5, Spring Cloud 2024.0.1, Spring AI 1.0.0 GA, PostgreSQL (`pgvector`), Apache Kafka (KRaft), Ollama (`nomic-embed-text`), Groq (Meta Llama), and React 18.

The platform centralizes support ticket workflows, simulated order lookups, role-based access control, policy document ingestion, Retrieval-Augmented Generation (RAG), AI ticket triage/agent assist, authorized read-only AI tool calling, and asynchronous Kafka notifications.

---

## 2. System Context Diagram

```mermaid
flowchart LR
    Customer["Customer"]
    Agent["Support Agent"]
    Admin["Administrator"]
    Resolva["Resolva Platform"]
    Groq["Groq OpenAI-Compatible API (Meta Llama)"]
    Ollama["Local Ollama (nomic-embed-text)"]

    Customer -->|"Tickets, Orders, AI Chat"| Resolva
    Agent -->|"Assigned Tickets, AI Assist"| Resolva
    Admin -->|"Users, Assignments, Knowledge Base"| Resolva
    Resolva -->|"Chat & Classification Prompts (HTTPS)"| Groq
    Resolva -->|"Text Embeddings (HTTP :11434)"| Ollama
```

---

## 3. Container Architecture Diagram

```mermaid
flowchart TB
    Browser["React SPA (resolva-web: 5173 / 3000)"]

    subgraph Edge["Edge Layer"]
        GW["api-gateway :8080 (Spring Cloud Gateway WebFlux)"]
    end

    subgraph Services["Backend Microservices (Java 21 / Spring Boot 3.4.5)"]
        Auth["auth-service :8081"]
        Support["support-service :8082"]
        Knowledge["knowledge-ai-service :8083"]
        Notif["notification-service :8084"]
    end

    subgraph Infra["Infrastructure (Docker network: resolva-net)"]
        PG["resolva-postgres (pgvector/pgvector:pg16 :5432)"]
        Kafka["resolva-kafka (apache/kafka:3.9.0 KRaft :9092/:29092)"]
        Ollama["resolva-ollama (:11434)"]
    end

    Groq["Groq API (llama-3.3-70b-versatile)"]

    Browser -->|"/api/*"| GW
    GW -->|"/api/auth/**, /api/users/**"| Auth
    GW -->|"/api/tickets/**, /api/orders/**"| Support
    GW -->|"/api/knowledge/**, /api/ai/**"| Knowledge
    GW -->|"/api/notifications/**"| Notif

    Knowledge -->|"RestClient + Forwarded Bearer JWT"| Support
    Knowledge -->|"Embeddings"| Ollama
    Knowledge -->|"Chat / Tool Calling / Classify"| Groq

    Support -->|"Publish resolva.ticket.events"| Kafka
    Kafka -->|"Consume (resolva-notification-group)"| Notif

    Auth ---|"resolva_auth_db"| PG
    Support ---|"resolva_support_db"| PG
    Knowledge ---|"resolva_knowledge_db + vector_store"| PG
    Notif ---|"resolva_notification_db"| PG
```

---

## 4. Microservice Inventory

| Service | Package | Port | Database | Responsibility |
|---|---|---|---|---|
| `api-gateway` | `com.resolva.gateway` | `8080` | None | Reactive routing, single CORS source, HS256 JWT validation, `X-Correlation-Id`, JSON error handling |
| `auth-service` | `com.resolva.auth` | `8081` | `resolva_auth_db` | Registration (`CUSTOMER`), login, BCrypt hashing, HS256 JWT issuance, user administration |
| `support-service` | `com.resolva.support` | `8082` | `resolva_support_db` | Tickets, threaded messages, simulated orders, ownership rules, Kafka event publishing |
| `knowledge-ai-service` | `com.resolva.knowledge` | `8083` | `resolva_knowledge_db` | PDF/TXT upload, chunking, Ollama embeddings, pgvector HNSW search, RAG chat, classification, agent assist, read-only tools |
| `notification-service` | `com.resolva.notification` | `8084` | `resolva_notification_db` | Kafka event consumption (`resolva.ticket.events`), idempotent notification storage, read state API |
| `frontend` (`resolva-web`) | React 18 + Vite 6 | `5173` / `3000` | None | Role-aware dashboard, ticket workspace, orders, knowledge upload, AI chat, notifications, users |

---

## 5. AI & RAG Architecture

- **Separated Inference & Embeddings**: Chat generation uses **Groq** via Spring AI's OpenAI-compatible client (`spring.ai.model.chat=openai`), while embeddings use local **Ollama** (`spring.ai.model.embedding=ollama`, `nomic-embed-text`, 768 dimensions). All unused Spring AI models (`audio`, `image`, `moderation`) are set to `none` to prevent bean conflicts.
- **Vector Storage**: `pgvector` HNSW index with `COSINE_DISTANCE` inside `resolva_knowledge_db.vector_store`.
- **Access-Scoped Retrieval**: Every chunk carries `documentId`, `filename`, `chunkIndex`, `category`, and `accessScope` (`PUBLIC` or `INTERNAL`). Customer queries filter `accessScope == 'PUBLIC'`.
- **Prompt-Injection Defense**: Retrieved chunks are wrapped in `<document_context>...</document_context>` delimiters with explicit system rules treating document content strictly as untrusted data.
- **Authorized Tool Calling**: Four read-only Spring AI `@Tool` methods call `support-service` through `RestClient`, forwarding the caller's verified JWT from `SecurityContextHolder`. No user ID is ever accepted from the LLM.

---

## 6. Security Architecture

- **Stateless HS256 JWT**: Issued by `auth-service` (`iss=https://auth.resolva.io`) and validated independently by the gateway and all 4 resource servers. Every `SecurityConfig` asserts `keyBytes.length >= 32` at startup.
- **RBAC + Resource Ownership**: `CUSTOMER`, `SUPPORT_AGENT`, and `ADMIN` roles enforced with `@PreAuthorize` plus service-layer ownership checks.
- **Password & Upload Safety**: BCrypt hashing; PDF/TXT allow-list; 10 MB max; UUID-based stored filenames; `storagePath` excluded from API responses and LLM context.
- **Frontend Token Storage**: JWT is stored in `sessionStorage` + Redux Toolkit instead of `localStorage`. **Trade-off**: `sessionStorage` reduces cross-session persistence risk compared to `localStorage`, but production deployments should transition to `HttpOnly; Secure; SameSite=Strict` cookies issued across the API gateway to mitigate XSS token theft.
- **Container & Proxy Hardening**: Non-root `appuser:appgroup` in all 5 backend Dockerfiles; Nginx security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`) in `frontend/nginx.conf`.
- **Actuator Exposure**: Only `/actuator/health` is exposed with `show-details: never`.

---

## 7. Non-Functional Requirements (NFRs)

| Category | Target / Implementation |
|---|---|
| Scalability | Stateless REST services, isolated DB per service, horizontal scaling ready |
| Reliability | Gateway returns unified JSON `503` when downstream is down; Kafka consumer uses `ErrorHandlingDeserializer` + `DefaultErrorHandler` (`FixedBackOff(1000L, 2)`); `RestClient` enforces 5s connect / 15s read timeouts |
| Performance | Targeted B-tree indexes, HNSW vector index, pagination on list APIs, `topK=5`, bounded chat history (`10` messages), `open-in-view: false`, Hikari pool size `10` |
| Maintainability | Self-contained services (no shared module), Java `record` DTOs, Flyway `V1__init_schema.sql`, `ddl-auto: validate`, OpenAPI 3 / Swagger UI |

---

## 8. Architecture Decision Records (ADRs)

1. **ADR-001 — Database-per-Service on Single PostgreSQL Instance**: Provides strict data isolation with zero cross-service FKs while keeping local setup lightweight.
2. **ADR-002 — Self-Contained Microservices (No Shared Library Module)**: Duplicates tiny contract DTOs (`TicketEvent`, `ApiError`) to preserve independent build/deploy lifecycles and avoid coupling.
3. **ADR-003 — Separate Chat Provider (Groq) and Embedding Provider (Ollama)**: Groq focuses on fast Llama inference without guaranteeing matching embeddings; Ollama runs `nomic-embed-text` locally for free, deterministic 768-dim vectors.
4. **ADR-004 — Type-Headerless JSON Kafka Serialization**: Avoids coupling producer/consumer Java package names (`com.resolva.support` vs `com.resolva.notification`) via `ADD_TYPE_INFO_HEADERS=false` + `VALUE_DEFAULT_TYPE`.
5. **ADR-005 — Reactive API Gateway with Single CORS Source**: Uses Spring Cloud Gateway (WebFlux) without `spring-boot-starter-web` and configures CORS solely in `SecurityConfig` to prevent duplicate header failures.
6. **ADR-006 — JWT Forwarding for AI Tool Calling**: `SupportServiceClient` propagates the caller's verified JWT so `support-service` enforces the exact same ownership and RBAC rules for AI queries as for direct UI calls.
7. **ADR-007 — Synchronous Document Ingestion**: Chosen for clarity and immediate status feedback (`PROCESSED`/`FAILED`) in initial scope; async queue ingestion is reserved for the roadmap.

---

## 9. Risks & Future Roadmap

- **Risks**: Groq free-tier rate limits, LLM hallucinations on ambiguous queries, local Ollama cold-start memory usage, synchronous large-PDF latency.
- **Out of Scope (v1)**: Redis, Kubernetes, Prometheus/Grafana, distributed tracing, Kafka Streams, Schema Registry, Saga/Outbox patterns, real payment gateways/refunds, OCR/DOCX, fine-tuning, multi-agent orchestration.
- **Roadmap**: HttpOnly cookie auth, async Kafka document ingestion pipeline, hybrid BM25 + vector reranking, Testcontainers CI suite, OpenTelemetry tracing, and Kubernetes Helm charts.
