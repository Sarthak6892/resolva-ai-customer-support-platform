# Resolva — Low-Level Design (LLD)

## 1. Layered Package Layout

Every backend service uses `com.resolva.<service>` with clean separation of concerns:

- `config/` — `SecurityConfig`, `OpenApiConfig`, plus service-specific configs (`CorrelationIdFilter`, `KafkaProducerConfig`, `KafkaConsumerConfig`, `AiConfig`, `RestClientConfig`)
- `controller/` — Thin REST controllers delegating to services
- `dto/request/`, `dto/response/`, `dto/event/` — Immutable Java `record` DTOs
- `entity/` — JPA entities & enums (never exposed directly over REST)
- `exception/` — Custom runtime exceptions + `@RestControllerAdvice GlobalExceptionHandler` (or `GatewayGlobalErrorHandler` on gateway)
- `mapper/` — Entity-to-DTO mappers
- `repository/` — Spring Data JPA repositories
- `security/` — `JwtProperties`, `JwtTokenProvider` (`auth-service`)
- `service/` — Business logic, transactions, seeders, Kafka & AI orchestration

---

## 2. Entity-Relationship Diagrams (Isolated Databases)

### 2.1 `resolva_auth_db` (`auth-service`)
```mermaid
erDiagram
    users {
        UUID id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR password
        VARCHAR role
        BOOLEAN enabled
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }
```

### 2.2 `resolva_support_db` (`support-service`)
```mermaid
erDiagram
    tickets ||--o{ ticket_messages : has
    tickets {
        UUID id PK
        UUID customer_id "logical ref to auth users.id"
        UUID assigned_agent_id "nullable logical ref"
        VARCHAR title
        TEXT description
        VARCHAR category
        VARCHAR priority
        VARCHAR status
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }
    ticket_messages {
        UUID id PK
        UUID ticket_id FK
        UUID sender_id "logical ref"
        VARCHAR sender_type
        TEXT message
        TIMESTAMPTZ created_at
    }
    orders {
        UUID id PK
        UUID customer_id "logical ref"
        VARCHAR order_number UK
        NUMERIC total_amount
        VARCHAR status
        TIMESTAMPTZ estimated_delivery
        TIMESTAMPTZ created_at
    }
```

### 2.3 `resolva_knowledge_db` (`knowledge-ai-service`)
```mermaid
erDiagram
    conversations ||--o{ chat_messages : contains
    documents {
        UUID id PK
        VARCHAR filename
        VARCHAR file_type
        VARCHAR category
        VARCHAR access_scope
        VARCHAR storage_path "internal only"
        UUID uploaded_by "logical ref"
        VARCHAR status
        INTEGER chunk_count
        TEXT error_message
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }
    conversations {
        UUID id PK
        UUID user_id "logical ref"
        VARCHAR title
        TIMESTAMPTZ created_at
        TIMESTAMPTZ updated_at
    }
    chat_messages {
        UUID id PK
        UUID conversation_id FK
        VARCHAR role
        TEXT content
        TIMESTAMPTZ created_at
    }
    vector_store {
        UUID id PK
        TEXT content
        JSON metadata "documentId, filename, chunkIndex, category, accessScope"
        VECTOR embedding "768-dim HNSW cosine"
    }
```

### 2.4 `resolva_notification_db` (`notification-service`)
```mermaid
erDiagram
    notifications {
        UUID id PK
        UUID event_id UK
        VARCHAR event_type
        UUID ticket_id "logical ref"
        UUID recipient_id "logical ref"
        TEXT message
        BOOLEAN is_read
        TIMESTAMPTZ created_at
    }
```

---

## 3. Ticket State Machine

```mermaid
stateDiagram-v2
    [*] --> OPEN : Customer creates ticket
    OPEN --> ASSIGNED : Admin assigns agent
    ASSIGNED --> IN_PROGRESS : Agent starts work
    IN_PROGRESS --> RESOLVED : Agent resolves issue
    RESOLVED --> CLOSED : Agent/Admin closes ticket
    RESOLVED --> IN_PROGRESS : Issue persists
```

---

## 4. Sequence Diagrams

### 4.1 Authentication (Login)
```mermaid
sequenceDiagram
    participant U as React UI
    participant GW as api-gateway
    participant A as auth-service
    participant DB as resolva_auth_db
    U->>GW: POST /api/auth/login
    GW->>A: Forward + X-Correlation-Id
    A->>DB: findByEmailIgnoreCase
    DB-->>A: User (BCrypt hash)
    A->>A: Verify password & enabled flag
    A->>A: Sign HS256 JWT (sub, role, iss, exp)
    A-->>GW: 200 AuthResponse
    GW-->>U: 200 AuthResponse (stored in sessionStorage + Redux)
```

### 4.2 Ticket Creation & Kafka Notification
```mermaid
sequenceDiagram
    participant U as Customer UI
    participant GW as api-gateway
    participant S as support-service
    participant K as Kafka (resolva.ticket.events)
    participant N as notification-service
    U->>GW: POST /api/tickets (Bearer JWT)
    GW->>S: Forward + validated JWT
    S->>S: Save ticket (status=OPEN)
    S-->>K: Publish TICKET_CREATED (type-headerless JSON)
    S-->>U: 201 TicketResponse
    K->>N: Consume (resolva-notification-group)
    N->>N: Idempotency check (existsByEventId)
    N->>N: Persist Notification row
```

### 4.3 Document Ingestion Pipeline
```mermaid
sequenceDiagram
    participant A as Admin UI
    participant K as knowledge-ai-service
    participant E as Ollama (nomic-embed-text)
    participant V as pgvector (vector_store)
    A->>K: POST /api/knowledge/documents (PDF/TXT, scope)
    K->>K: Validate ext/size + store UUID filename
    K->>K: Extract & clean text (UPLOADED -> PROCESSING)
    K->>K: DocumentChunker (800 words, 100 overlap + metadata)
    K->>E: Generate 768-dim embeddings
    E-->>K: Float vectors
    K->>V: vectorStore.add(chunks)
    K->>K: Mark PROCESSED (chunkCount) or FAILED (errorMessage)
    K-->>A: 201 DocumentResponse (no storagePath)
```

### 4.4 RAG Chat & Authorized Tool Calling
```mermaid
sequenceDiagram
    participant U as Customer UI
    participant K as knowledge-ai-service
    participant V as pgvector
    participant G as Groq (Llama 3.3 70B)
    participant S as support-service
    U->>K: POST /api/ai/chat (Bearer JWT)
    K->>K: Load owned conversation (last 10 msgs)
    K->>V: similaritySearch (topK=5, threshold=0.35, accessScope='PUBLIC')
    V-->>K: Matching chunks + SourceReferences
    K->>G: System prompt (<document_context>) + history + @Tool definitions
    G-->>K: Tool call getOrderStatus("ORD-1001")
    K->>S: GET /api/orders/ORD-1001 (forwarded Bearer JWT)
    S-->>K: Authorized OrderResponse
    K->>G: Tool result
    G-->>K: Grounded final answer
    K->>K: Persist USER + ASSISTANT messages
    K-->>U: 200 ChatResponse (answer + deduplicated sources)
```

---

## 5. Kafka Event Contract

- **Topic**: `resolva.ticket.events` (1 partition, replication factor 1)
- **Consumer Group**: `resolva-notification-group`
- **Serialization**: JSON without type headers (`ADD_TYPE_INFO_HEADERS = false`, `USE_TYPE_INFO_HEADERS = false`, `VALUE_DEFAULT_TYPE = com.resolva.notification.dto.event.TicketEvent`, `TRUSTED_PACKAGES = *`)
- **Error Handling**: `ErrorHandlingDeserializer` + `DefaultErrorHandler` with `FixedBackOff(1000L, 2L)`
- **Event Types**: `TICKET_CREATED`, `TICKET_ASSIGNED`, `TICKET_STATUS_UPDATED`

```json
{
  "eventId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
  "eventType": "TICKET_CREATED",
  "ticketId": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb2001",
  "customerId": "33333333-3333-3333-3333-333333333333",
  "assignedAgentId": null,
  "status": "OPEN",
  "title": "Delivery update for ORD-1001",
  "timestamp": "2026-12-30T10:00:00Z"
}
```

---

## 6. AI Pipeline Specifications

- **Chunking**: `DocumentChunker` — configurable word window (`chunkSize=800`, `overlap=100`). Metadata keys: `documentId`, `filename`, `chunkIndex`, `category`, `accessScope`.
- **Retrieval**: `RagService` — `topK=5`, `similarityThreshold=0.35`, `filterExpression: accessScope == 'PUBLIC'` for `CUSTOMER`.
- **Read-Only Tools** (`SupportAssistantTools`):
  1. `getOrderStatus(orderNumber)` — regex validated `^[A-Za-z0-9-]{3,32}$`
  2. `getOrderDetails(orderNumber)` — regex validated
  3. `getTicketStatus(ticketId)` — UUID validated
  4. `getCustomerTickets()` — calls `/api/tickets?page=0&size=10`
- **Classification**: `POST /api/ai/classify-ticket` — strict enum validation against `TicketCategory` and `TicketPriority`, falling back to `GENERAL` / `MEDIUM`.
- **Agent Assist**: `POST /api/ai/agent-assist` — restricted to `SUPPORT_AGENT` and `ADMIN`; retrieves both `PUBLIC` and `INTERNAL` docs.

---

## 7. RBAC Matrix

| Capability | CUSTOMER | SUPPORT_AGENT | ADMIN |
|---|:---:|:---:|:---:|
| Register / Login | Public | Public | Public |
| View own profile (`/api/users/me`) | Yes | Yes | Yes |
| List / Manage users & roles | No | No | Yes |
| List active support agents | No | Yes | Yes |
| Create ticket | Yes | Yes | Yes |
| View/Message tickets | Own only | Assigned only | All |
| Assign ticket to agent | No | No | Yes |
| Update ticket status | No | Assigned only | All |
| View orders | Own only | All | All |
| List knowledge documents | `PUBLIC` only | All | All |
| Upload / Delete / Reprocess docs | No | No | Yes |
| AI Chat & Own Conversations | Yes (`PUBLIC` RAG) | Yes (All RAG) | Yes (All RAG) |
| AI Ticket Classification | Yes | Yes | Yes |
| AI Agent Assist | No | Yes | Yes |
| Notifications | Own only | All | All |

---

## 8. Unified Error Contract

```json
{
  "timestamp": "2026-12-30T10:00:00Z",
  "status": 404,
  "error": "RESOURCE_NOT_FOUND",
  "message": "Ticket not found",
  "path": "/api/tickets/123"
}
```

---

## 9. Connection Pools & Timeouts

| Component | Setting | Value |
|---|---|---|
| HikariCP (all 4 DB services) | `maximum-pool-size` / `minimum-idle` | `10` / `2` |
| HikariCP | `connection-timeout` / `idle-timeout` | `10s` / `300s` |
| API Gateway HTTP client | `connect-timeout` / `response-timeout` | `5s` / `60s` |
| `SupportServiceClient` (`RestClient`) | `connect-timeout` / `read-timeout` | `5s` / `15s` |
| Frontend Axios client | `timeout` | `60s` |
| Multipart upload limit | `max-file-size` / `max-request-size` | `10MB` / `11MB` |

---

## 10. Unit Test Plan (Mocked — No Live APIs/Brokers)

| Test Class | Service | Coverage |
|---|---|---|
| `ApiGatewayApplicationTests` | `api-gateway` | JWT secret length enforcement, decoder creation, correlation ID filter |
| `AuthServiceTest` | `auth-service` | Registration `CUSTOMER` default + BCrypt hashing, duplicate email conflict, login success/failure/disabled |
| `TicketServiceTest` | `support-service` | Create + Kafka publish, ownership rejection, assign status transition, customer status denial |
| `TicketEventConsumerTest` | `notification-service` | `TICKET_CREATED` persistence, `TICKET_ASSIGNED` agent routing, duplicate `eventId` idempotency |
| `DocumentChunkerTest` | `knowledge-ai-service` | Overlapping word-window chunking, metadata retention, blank input handling |
| `DocumentServiceTest` | `knowledge-ai-service` | TXT upload/process flow, unsupported extension rejection, vector deletion on delete |
| `ChatServiceClassificationTest` | `knowledge-ai-service` | Valid JSON parsing, markdown fence stripping, invalid enum & malformed JSON fallback |
| `SupportAssistantToolsTest` | `knowledge-ai-service` | Filtered order summary, SQL-like order input rejection, UUID ticket validation |
