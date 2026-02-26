## ConstructIQ – Backend Services and APIs (Phase 1)

This document describes the initial backend service structure and the main APIs for Phase 1 of ConstructIQ.

Phase 1 focuses on a **single Spring Boot application** (`constructiq-api`) organized into clear **domain modules**. These modules can later be spun out into separate microservices if needed.

---

## 1. Service Layout

Backend directory structure:

```text
backend/
  pom.xml                 (parent POM for backend)
  constructiq-api/
    pom.xml               (Spring Boot app)
    src/main/java/com/constructiq/api/
      ConstructIqApiApplication.java
      config/
      auth/
      orchestrator/
      supplier/
      price/
      invoice/
      payroll/
      document/
      common/
    src/main/resources/
      application.yml
```

### 1.1 Modules / Packages

- `config/`
  - Spring configuration (datasource, OpenAPI, Azure clients, etc.).

- `auth/`
  - Security configuration (Azure AD OIDC, JWT validation).
  - Role-to-permission mapping utilities.

- `orchestrator/`
  - Chat/orchestration controller (`ChatController`).
  - Orchestrator service (`ChatOrchestratorService`) that:
    - Builds LLM prompts and tool schemas.
    - Calls Azure OpenAI.
    - Dispatches tool calls to domain services.

- `supplier/`
  - REST controller: `/api/v1/suppliers`.
  - Service: `SupplierService`.
  - Repository: `SupplierRepository` (Spring Data JPA).
  - DTOs for supplier search and response.

- `price/`
  - REST controller: `/api/v1/prices`.
  - Service: `PriceService`.
  - Repository: `PriceRecordRepository`.

- `invoice/`
  - REST controller: `/api/v1/invoices`.
  - Service: `InvoiceService`.
  - Repositories: `InvoiceRepository`, `PaymentRepository`, `InvoicePaymentLinkRepository`.

- `payroll/`
  - REST controller: `/api/v1/payroll`.
  - Service: `PayrollService`.
  - Repository: `PayrollSummaryRepository`.

- `document/`
  - REST controller: `/api/v1/documents`.
  - Service: `DocumentService`.
  - Repository: `DocumentRepository`.
  - Client for Azure AI Search (for later document-based APIs).

- `common/`
  - Shared DTOs, error handling, logging helpers.

---

## 2. Core APIs (Phase 1)

All endpoints are prefixed with `/api/v1`.

### 2.1 Chat / Orchestrator API

#### 2.1.1 POST `/chat/query`

**Purpose**: Single entrypoint for free-text questions.

**Request body:**

```json
{
  "query": "Has invoice INV-882 already been paid?",
  "context": {
    "projectId": null,
    "language": "en"
  },
  "conversationId": "optional-uuid"
}
```

**Response body:**

```json
{
  "conversationId": "uuid",
  "answer": "Invoice INV-882 from Supplier ABC for 12,500 is fully paid on 2025-07-12.",
  "sources": [
    {
      "type": "INVOICE",
      "entityId": "inv_123",
      "invoiceNumber": "INV-882",
      "system": "ERP1",
      "link": "https://erp1/invoices/INV-882"
    },
    {
      "type": "PAYMENT",
      "entityId": "pay_456",
      "paymentRef": "PAY-2025-07-12-01",
      "system": "ERP1"
    }
  ],
  "confidence": 0.94,
  "warnings": []
}
```

### 2.2 Supplier API

#### 2.2.1 GET `/suppliers/search`

**Purpose**: Search suppliers by name, code, alias.

**Query parameters:**

- `q` – free text (required).
- `limit` – maximum results (default 20).
- `offset` – pagination offset.

**Response:**

```json
{
  "results": [
    {
      "supplierId": "sup_001",
      "erpSupplierCode": "ABC001",
      "name": "ABC Concrete Ltd",
      "contactName": "John Doe",
      "phone": "+1 555 123 456",
      "email": "john.doe@abcconcrete.com",
      "address": "123 Industrial Road, City",
      "paymentTerms": "60 days from invoice date",
      "sourceSystem": "ERP1"
    }
  ]
}
```

### 2.3 Price API

#### 2.3.1 POST `/prices/last`

**Purpose**: Retrieve the most recent prices for an item.

**Request body:**

```json
{
  "itemIdentifier": {
    "itemCode": "C25CONC",
    "description": null
  },
  "supplierId": null,
  "projectId": null,
  "limit": 3
}
```

**Response:**

```json
{
  "itemId": "item_1001",
  "itemCode": "C25CONC",
  "description": "25MPa ready-mix concrete",
  "results": [
    {
      "supplierId": "sup_001",
      "supplierName": "ABC Concrete Ltd",
      "unitPrice": 95.0,
      "currency": "USD",
      "unitOfMeasure": "m3",
      "effectiveDate": "2025-01-15",
      "sourceType": "ERP_PO",
      "sourceReference": {
        "system": "ERP1",
        "poNumber": "PO-2025-00123",
        "lineItemId": "po_line_001"
      }
    }
  ]
}
```

### 2.4 Invoice API

#### 2.4.1 GET `/invoices/{invoiceNumber}/status`

**Purpose**: Get invoice header + payment status.

**Response:**

```json
{
  "invoiceId": "inv_123",
  "invoiceNumber": "INV-882",
  "supplierId": "sup_001",
  "supplierName": "ABC Concrete Ltd",
  "invoiceDate": "2025-06-15",
  "dueDate": "2025-07-15",
  "totalAmount": 12500.0,
  "currency": "USD",
  "status": "PAID",
  "payments": [
    {
      "paymentId": "pay_456",
      "paymentDate": "2025-07-12",
      "amount": 12500.0,
      "paymentRef": "PAY-2025-07-12-01"
    }
  ],
  "sources": [
    {
      "system": "ERP1",
      "link": "https://erp1/invoices/INV-882"
    }
  ],
  "dataAsOf": "2025-07-20T02:00:00Z"
}
```

#### 2.4.2 POST `/invoices/unpaid`

**Purpose**: Filter and list unpaid invoices above thresholds.

**Request body:**

```json
{
  "minAmount": 5000.0,
  "projectId": null,
  "supplierId": null,
  "ageingBuckets": [">30", ">60"]
}
```

**Response (simplified):**

```json
{
  "results": [
    {
      "invoiceId": "inv_200",
      "invoiceNumber": "INV-200",
      "supplierName": "ABC Concrete Ltd",
      "projectCode": "PRJ-001",
      "invoiceDate": "2025-05-01",
      "dueDate": "2025-06-01",
      "totalAmount": 6000.0,
      "currency": "USD",
      "status": "OPEN",
      "ageingBucket": ">60",
      "dataAsOf": "2025-07-20T02:00:00Z"
    }
  ]
}
```

### 2.5 Payroll API (Summary Only in Phase 1)

#### 2.5.1 POST `/payroll/salary-summary`

**Purpose**: Aggregate salary costs for a period and project/site (role-restricted).

**Request body:**

```json
{
  "period": "2025-01",
  "projectId": "proj_01",
  "groupBy": "site"
}
```

**Response:**

```json
{
  "period": "2025-01",
  "projectId": "proj_01",
  "summaries": [
    {
      "siteId": "site_001",
      "siteName": "Site A",
      "totalGross": 100000.0,
      "totalNet": 75000.0,
      "employeeCount": 45
    }
  ],
  "restrictedFields": true
}
```

### 2.6 Document API

#### 2.6.1 GET `/documents/{documentId}`

**Purpose**: Retrieve document metadata and a signed URL (if applicable).

**Response:**

```json
{
  "documentId": "doc_123",
  "fileName": "INV-882.pdf",
  "fileType": "PDF",
  "docType": "INVOICE",
  "projectId": "proj_01",
  "supplierId": "sup_001",
  "invoiceId": "inv_123",
  "sourceSystem": "SharePoint",
  "downloadUrl": "https://signed-url/...",
  "createdAt": "2025-06-16T09:00:00Z"
}
```

---

## 3. Internal Tool Interfaces for AI Orchestration

These are **in-process interfaces** (not public HTTP) that the orchestrator exposes to the LLM as “tools” (function calling).

Example tool definitions (conceptual, not code):

- `SupplierLookupTool`
  - Input: `{ "query": "ABC Concrete" }`
  - Output: list of matching suppliers with IDs and contacts.

- `PriceLookupTool`
  - Input: `{ "itemCode": "C25CONC", "limit": 3 }`
  - Output: latest `PriceRecord` entries.

- `InvoiceStatusTool`
  - Input: `{ "invoiceNumber": "INV-882" }`
  - Output: invoice + payment info (as above).

- `UnpaidInvoiceFilterTool`
  - Input: filters (minAmount, projectId, ageingBuckets).
  - Output: list of invoice summaries.

- `PayrollSummaryTool`
  - Input: period + optional project/site.
  - Output: aggregated payroll summary for authorized users.

The **orchestrator** validates user roles and arguments before calling these tools.

---

## 4. Error Handling & Conventions

- Use consistent error structure:

```json
{
  "timestamp": "2025-07-20T12:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "User is not authorized to access payroll summary.",
  "path": "/api/v1/payroll/salary-summary"
}
```

- Map domain-specific errors to appropriate HTTP codes:
  - 400 – validation errors (missing parameters, invalid formats).
  - 401 – unauthenticated.
  - 403 – unauthorized (RBAC).
  - 404 – entity not found (e.g., invoice not found).
  - 500 – unexpected server errors.

---

## 5. Next Steps

- Implement **Spring Security** integration with Azure AD.
- Implement JPA entities and repositories based on the canonical schema (`data-model.md`).
- Implement controllers and services matching the APIs above.
- Add OpenAPI documentation (springdoc-openapi) for clear API definitions.

