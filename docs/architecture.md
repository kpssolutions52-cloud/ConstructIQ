## ConstructIQ – Architecture Overview

This document describes the initial architecture for ConstructIQ, an internal **construction finance and document intelligence copilot**. It focuses on the Phase 1 scope: a **read-only, source-grounded assistant for accounts and procurement**.

---

## 1. Architectural Goals

- **Trust and auditability**
  - Every answer must be grounded in verifiable sources (ERP, Excel, PDFs, contracts).
  - Clear citations and data lineage for audits.

- **Security and access control**
  - Integrate with enterprise identity (Azure AD/Entra ID).
  - Enforce role-based access at the API/tool level.

- **Extensibility**
  - Start with a modular monolith backend, with clear boundaries that can be split into microservices.
  - Support new use cases (anomaly detection, drawing intelligence, workflows) without major redesign.

- **Performance and reliability**
  - Handle concurrent queries from finance/procurement users with low latency and high availability.

---

## 2. High-Level Logical Architecture

Logical view of ConstructIQ:

```text
[Users]
  - Accounts / Finance
  - Procurement
  - Payroll / HR
  - Project Managers
       |
       v
[Frontend (React SPA)]
       |
   HTTPS / OIDC
       |
[API Gateway / Ingress]
       |
[ConstructIQ Backend (Spring Boot)]
  - Auth & RBAC
  - Orchestrator / Chat API
  - Domain APIs (supplier, price, invoice, payroll)
       |
       +------------------------+
       |                        |
[Domain Services]         [Admin / Monitoring]
  |   |   |   |
  |   |   |   +------+
  |   |   |          |
  v   v   v          v
[Canonical DB]   [Search / RAG]   [LLM (Azure OpenAI)]
  (PostgreSQL)   (Azure AI Search)     ^
      ^                 ^              |
      |                 |              |
[Ingestion Service]-----+--------------+
      ^
      |
[ERP Systems, Excel/SharePoint, Document Storage]
```

Key ideas:

- The **backend orchestrator** is the single entry point for AI behavior.
- **Domain services** are responsible for structured data lookups and business rules.
- **Azure AI Search** and **Azure Document Intelligence** handle document indexing and OCR.
- **Azure OpenAI** is only used as:
  - An intent and tool-orchestration layer.
  - A summarization and explanation engine over retrieved, trusted data.

---

## 3. Component Overview

### 3.1 Frontend

- **Technology**: React + TypeScript (SPA)
- **Responsibilities**:
  - Chat-like interface for free-form questions.
  - Structured forms for common queries:
    - Invoice status.
    - Unpaid invoices list.
    - Last price lookup.
  - Display of:
    - Answers with tables.
    - Source citations and deep links to ERP/SharePoint.
  - Authentication using Azure AD (OpenID Connect).

### 3.2 Backend – ConstructIQ API

- **Technology**: Java 21 + Spring Boot 3
- **Key modules**:
  - **Auth & RBAC**
    - Validate JWT from Azure AD.
    - Map user to internal roles (accounts, procurement, payroll, PM, auditor, admin).
  - **Chat / Orchestrator API**
    - `/api/v1/chat/query`
    - Accepts free-text question and context.
    - Builds prompts and tool schemas for Azure OpenAI.
    - Executes tool calls and composes final response JSON.
  - **Domain APIs**
    - Supplier, price, invoice, payroll endpoints for direct integration (non-chat UIs, reports).
  - **Admin APIs**
    - Ingestion health, source configuration, audit logs (later).

### 3.3 Domain Services Layer

Implemented initially as modules/packages inside the same Spring Boot app, but **logically separable**:

- `SupplierService`
- `PriceService`
- `InvoiceService`
- `PayrollService`
- `DocumentService`

Responsibilities:

- Encapsulate business logic and SQL/ERP calls for their domain.
- Guarantee that only authorized data is returned (respect RBAC).
- Expose both:
  - Internal methods (for tools/orchestrator).
  - REST endpoints (for direct access from UI or other systems).

### 3.4 Canonical Data Store

- **Technology**: PostgreSQL
- **Purpose**:
  - Normalize data from multiple sources (ERP, Excel, PDFs).
  - Provide a single, consistent schema for:
    - `Supplier`, `Item`, `PriceRecord`, `Invoice`, `Payment`, `PayrollSummary`, `Project`, `Document`.
  - Enable fast, reliable structured queries.

Data is imported via ingestion pipelines (see below) and used by:

- Domain services for structured lookups.
- AI orchestration for “ground truth” answers (e.g., “has invoice X been paid?”).

### 3.5 Search / Retrieval Layer

- **Technology**: Azure AI Search

Responsibilities:

- Index:
  - Contracts (PDF/Word).
  - Invoices (text + metadata).
  - BOQ/spec documents.
  - Supplier documents.
- Store:
  - Chunked text (per section/page).
  - Metadata (document type, supplier, project, invoice number, page numbers, etc.).
  - Embeddings for semantic search.
- Serve:
  - Top-k snippets for document-based questions (e.g., “payment term in this subcontract PDF”).

### 3.6 LLM Layer (Azure OpenAI)

- **Role**:
  - Understand user questions.
  - Choose the right tools (domain services, search queries).
  - Summarize tool outputs and document snippets into clear answers.
- **Constraints**:
  - Must not rely on its own “knowledge” for internal data.
  - Must only answer using:
    - Tool outputs.
    - Retrieved document chunks.
  - Must provide citations and indicate confidence.

---

## 4. Ingestion & Integration Architecture

### 4.1 ERP Integration

- **Pattern**: Scheduled ETL (Phase 1), with optional near-real-time updates later.
- **Options**:
  - ERP REST/ODATA APIs (preferred).
  - Read-only reporting database / views (if APIs limited).

**Flow**:

1. `ingestion-service` fetches data from ERP:
   - Suppliers, items, invoices, payments, projects.
2. Maps ERP records to canonical schema.
3. Upserts into PostgreSQL.
4. Records sync checkpoints in an `erp_sync_state` table.

### 4.2 Excel & SharePoint Integration

- **Technology**: Microsoft Graph API

**Flow**:

1. Configuration table defines:
   - Which workbooks/sheets.
   - Column-to-field mappings.
2. On schedule:
   - `ingestion-service` reads configured ranges via Graph.
   - Parses rows, maps to canonical entities (e.g., `PriceRecord`).
   - Stores snapshots and updates canonical tables.

### 4.3 Document Ingestion (PDFs, scanned docs, contracts)

- **Technology**:
  - Azure Blob Storage / SharePoint.
  - Azure AI Document Intelligence for OCR/extraction.
  - Azure AI Search for indexing.

**Flow**:

1. New or updated docs detected (by path, events, or scheduled scan).
2. `ingestion-service` stores metadata in `document` table.
3. Sends document to Azure Document Intelligence:
   - Extracts text, key-value pairs, tables.
4. Chunks content and indexes into Azure AI Search with metadata.

---

## 5. AI Orchestration Pattern

High-level sequence for a chat query:

```text
User -> Frontend -> /chat/query -> Orchestrator
  1. Build system prompt + tool schemas + user query.
  2. Call Azure OpenAI (tools-capable model).
  3. Model responds with tool call(s), e.g.:
       - InvoiceStatusTool(invoiceNumber="INV-882")
  4. Backend validates call, checks RBAC.
  5. Domain service executes:
       - Query canonical DB (and ERP if necessary).
  6. Tool result returned to model.
  7. Model composes answer with citations.
  8. Backend returns structured answer to frontend.
```

Document-type question variation:

```text
User -> /chat/query with document context
  1. Orchestrator chooses ContractClauseExtractionTool(docId, clauseType="payment_terms").
  2. Tool queries Azure AI Search for relevant chunks.
  3. Tool passes chunks to Azure OpenAI with constrained prompt.
  4. Model extracts clause text and summary with page refs.
  5. Backend returns extracted clause + summary + source info.
```

---

## 6. Deployment & Environments

- **Environments**:
  - `dev` – developer testing.
  - `test` – integration testing, UAT.
  - `prod` – production use.

- **Kubernetes (AKS)**:
  - Deploy `constructiq-api` and later `ingestion-service`, `admin-service` as pods.
  - Use Ingress controller + TLS certificates.

- **Configuration management**:
  - Use Spring profiles (`dev`, `test`, `prod`).
  - Store secrets in Azure Key Vault (connection strings, API keys).

---

## 7. Phase 1 Scope (Architecture View)

Included in Phase 1:

- Single backend Spring Boot app (`constructiq-api`) with:
  - Orchestrator.
  - Supplier, price, invoice, payroll, document modules.
- React frontend with:
  - Chat panel.
  - Unpaid invoices screen.
  - Invoice status lookup.
- Canonical DB with core tables.
- Minimal ingestion:
  - ERP → suppliers, items, invoices, payments.
  - 1–2 key Excel workbooks (prices, supplier contacts).
  - Basic invoice PDF ingestion and indexing.
- Azure OpenAI integration with tools pattern.
- Azure AI Search index for contracts and invoices.

Excluded from Phase 1:

- Automated anomaly detection.
- Deep drawing/BOQ intelligence.
- Write-back to ERP (draft POs/journals).

