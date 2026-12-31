# Resolva — API Reference

All frontend and external API calls enter through the **API Gateway** at `http://localhost:8080`.
Protected endpoints require the header:

```text
Authorization: Bearer <accessToken>
```

---

## 1. Swagger / OpenAPI & Health Probes

| Service | Swagger UI | OpenAPI JSON | Health Probe |
|---|---|---|---|
| `api-gateway` | N/A (WebFlux) | N/A | `GET http://localhost:8080/actuator/health` |
| `auth-service` | `http://localhost:8081/swagger-ui.html` | `http://localhost:8081/v3/api-docs` | `GET http://localhost:8081/actuator/health` |
| `support-service` | `http://localhost:8082/swagger-ui.html` | `http://localhost:8082/v3/api-docs` | `GET http://localhost:8082/actuator/health` |
| `knowledge-ai-service` | `http://localhost:8083/swagger-ui.html` | `http://localhost:8083/v3/api-docs` | `GET http://localhost:8083/actuator/health` |
| `notification-service` | `http://localhost:8084/swagger-ui.html` | `http://localhost:8084/v3/api-docs` | `GET http://localhost:8084/actuator/health` |

All health endpoints expose `{"status":"UP"}` (`show-details: never`).

---

## 2. Authentication & Users (`auth-service`)

| Method | Path | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new `CUSTOMER` account |
| `POST` | `/api/auth/login` | Public | Authenticate and receive HS256 JWT |
| `GET` | `/api/users/me` | Authenticated | Retrieve current user profile |
| `GET` | `/api/users?role=&page=0&size=20` | `ADMIN` | Paginated user listing |
| `GET` | `/api/users/agents` | `ADMIN`, `SUPPORT_AGENT` | List active support agents |
| `GET` | `/api/users/{id}` | `ADMIN` | Get user by UUID |
| `PATCH` | `/api/users/{id}/role` | `ADMIN` | Update user role |
| `PATCH` | `/api/users/{id}/status` | `ADMIN` | Enable or disable account |

### Sample Request — `POST /api/auth/login`
```json
{
  "email": "customer@resolva.io",
  "password": "Customer@123"
}
```

### Sample Response — `200 OK`
```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "user": {
    "id": "33333333-3333-3333-3333-333333333333",
    "name": "Jordan Customer",
    "email": "customer@resolva.io",
    "role": "CUSTOMER",
    "enabled": true,
    "createdAt": "2026-12-30T10:00:00Z",
    "updatedAt": "2026-12-30T10:00:00Z"
  }
}
```

---

## 3. Tickets & Orders (`support-service`)

| Method | Path | Access | Description |
|---|---|---|---|
| `POST` | `/api/tickets` | Authenticated | Create ticket & publish `TICKET_CREATED` |
| `GET` | `/api/tickets?status=&page=0&size=20` | Authenticated | List accessible tickets |
| `GET` | `/api/tickets/{id}` | Owner / Assigned Agent / `ADMIN` | Get ticket details |
| `PUT` | `/api/tickets/{id}` | Owner / Assigned Agent / `ADMIN` | Update title, description, category, priority |
| `PATCH` | `/api/tickets/{id}/assign` | `ADMIN` | Assign agent & publish `TICKET_ASSIGNED` |
| `PATCH` | `/api/tickets/{id}/status` | `ADMIN` / Assigned Agent | Update status & publish `TICKET_STATUS_UPDATED` |
| `POST` | `/api/tickets/{id}/messages` | Owner / Assigned Agent / `ADMIN` | Append message to ticket thread |
| `GET` | `/api/tickets/{id}/messages` | Owner / Assigned Agent / `ADMIN` | List messages chronologically |
| `GET` | `/api/orders` | Authenticated | List own orders (all for staff) |
| `GET` | `/api/orders/{orderNumber}` | Owner / Staff | Lookup order by number (e.g., `ORD-1001`) |

### Sample Request — `POST /api/tickets`
```json
{
  "title": "Duplicate payment for ORD-1001",
  "description": "My card was charged twice for order ORD-1001 today.",
  "category": "PAYMENT",
  "priority": "HIGH"
}
```

### Sample Response — `201 Created`
```json
{
  "id": "e4d909c2-90d0-4fb1-9ca0-68ffaddf22cf",
  "customerId": "33333333-3333-3333-3333-333333333333",
  "assignedAgentId": null,
  "title": "Duplicate payment for ORD-1001",
  "description": "My card was charged twice for order ORD-1001 today.",
  "category": "PAYMENT",
  "priority": "HIGH",
  "status": "OPEN",
  "createdAt": "2026-12-30T10:05:00Z",
  "updatedAt": "2026-12-30T10:05:00Z"
}
```

---

## 4. Knowledge Base & AI (`knowledge-ai-service`)

| Method | Path | Access | Description |
|---|---|---|---|
| `POST` | `/api/knowledge/documents` | `ADMIN` | Upload PDF/TXT (`multipart/form-data`: `file`, `category`, `accessScope`) |
| `GET` | `/api/knowledge/documents` | Authenticated | List documents (`PUBLIC` only for customers) |
| `GET` | `/api/knowledge/documents/{id}` | Authenticated | Get document metadata (no `storagePath`) |
| `DELETE` | `/api/knowledge/documents/{id}` | `ADMIN` | Delete document record, file, and vectors |
| `POST` | `/api/knowledge/documents/{id}/reprocess` | `ADMIN` | Purge old vectors and re-embed document |
| `POST` | `/api/ai/chat` | Authenticated | Grounded RAG chat + read-only tool calling |
| `POST` | `/api/ai/classify-ticket` | Authenticated | Recommend category, priority, summary |
| `POST` | `/api/ai/agent-assist` | `SUPPORT_AGENT`, `ADMIN` | Draft reply, summary, possible cause + sources |
| `GET` | `/api/ai/conversations` | Authenticated | List own conversations |
| `GET` | `/api/ai/conversations/{id}` | Owner | Retrieve conversation messages |
| `DELETE` | `/api/ai/conversations/{id}` | Owner | Delete conversation |

### Sample Request — `POST /api/ai/chat`
```json
{
  "conversationId": null,
  "message": "What is your refund policy?"
}
```

### Sample Response — `200 OK`
```json
{
  "conversationId": "9f8c6c91-0e61-4f86-9f63-3e6b3556d2a4",
  "answer": "According to refund-policy.txt, customers may request a full refund within 30 calendar days of delivery.",
  "sources": [
    {
      "documentId": "a1b2c3d4-0000-0000-0000-000000000001",
      "filename": "refund-policy.txt"
    }
  ],
  "insufficientContext": false
}
```

### Sample Request — `POST /api/ai/classify-ticket`
```json
{
  "title": "Charged twice",
  "description": "I paid for my order but the payment was deducted twice."
}
```

### Sample Response — `200 OK`
```json
{
  "category": "PAYMENT",
  "priority": "HIGH",
  "summary": "Customer reports duplicate payment deduction for an order."
}
```

---

## 5. Notifications (`notification-service`)

| Method | Path | Access | Description |
|---|---|---|---|
| `GET` | `/api/notifications` | Authenticated | List notifications (own for customer, all for staff) |
| `PATCH` | `/api/notifications/{id}/read` | Recipient / `ADMIN` | Mark notification as read |

---

## 6. Standard Error Contract

All 5 services return a consistent JSON body on errors:

```json
{
  "timestamp": "2026-12-30T10:00:00Z",
  "status": 403,
  "error": "ACCESS_DENIED",
  "message": "You do not have permission to access this resource",
  "path": "/api/knowledge/documents"
}
```

| HTTP Status | Error Code Example | When Returned |
|---|---|---|
| `400` | `VALIDATION_ERROR`, `INVALID_DOCUMENT`, `FILE_TOO_LARGE` | Validation failure, unsupported file, >10 MB |
| `401` | `UNAUTHORIZED`, `INVALID_CREDENTIALS` | Missing/invalid JWT or wrong password |
| `403` | `ACCESS_DENIED` | Insufficient role or ownership violation |
| `404` | `RESOURCE_NOT_FOUND` | Unknown entity UUID or order number |
| `409` | `CONFLICT` | Duplicate email on registration |
| `500` | `INTERNAL_SERVER_ERROR` | Unexpected backend error (no stack trace leaked) |
| `503` | `SERVICE_UNAVAILABLE` | Downstream service unreachable via gateway |
