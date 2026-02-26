## ConstructIQ – Phase 1 Backlog (Read-Only Assistant)

Phase 1 goal: deliver a **trusted, read-only AI assistant for accounts and procurement** that can answer key operational questions with source-grounded evidence.

---

## 1. Epics

- **E1 – Foundation & Security**
- **E2 – Canonical Data Model & DB**
- **E3 – Ingestion (ERP, Excel, Documents)**
- **E4 – Domain Services & APIs**
- **E5 – AI Orchestration & LLM Integration**
- **E6 – Frontend (Chat + Views)**
- **E7 – Observability & Governance**
- **E8 – Pilot & Evaluation**

---

## 2. Epic E1 – Foundation & Security

### E1.1 – Repository & Project Setup

- Create multi-module structure:
  - `backend/` with `constructiq-api` Spring Boot app.
  - `frontend/` React/TypeScript app.
  - `docs/` for architecture and design.

### E1.2 – Environment and Secrets

- Provision dev/test environments (Kubernetes or local Docker).
- Set up Azure AD app registrations for:
  - Backend API.
  - Frontend SPA.
- Configure secret storage (Azure Key Vault) for:
  - DB connection strings.
  - Azure OpenAI keys.
  - Azure AI Search keys.
  - Azure Document Intelligence keys.

### E1.3 – Authentication & RBAC

- Implement Azure AD OIDC in backend with Spring Security.
- Implement user bootstrap in DB (`app_user`, `role`, `user_role`).
- Define initial role matrix:
  - ACCOUNTS, PROCUREMENT, PAYROLL, PM, AUDITOR, ADMIN.
- Enforce basic role checks on high-sensitivity endpoints (e.g., payroll summary).

---

## 3. Epic E2 – Canonical Data Model & DB

### E2.1 – Schema Creation

- Create canonical tables:
  - `supplier`, `item`, `price_record`, `project`,
  - `invoice`, `payment`, `invoice_payment_link`,
  - `payroll_summary`, `document`,
  - `app_user`, `role`, `user_role`.
- Use Flyway or Liquibase migrations.

### E2.2 – JPA Entities & Repositories

- Implement JPA entities mirroring schema.
- Implement repositories:
  - `SupplierRepository`, `ItemRepository`, `PriceRecordRepository`,
  - `InvoiceRepository`, `PaymentRepository`, `InvoicePaymentLinkRepository`,
  - `PayrollSummaryRepository`, `DocumentRepository`.

---

## 4. Epic E3 – Ingestion (ERP, Excel, Documents)

### E3.1 – ERP Connector (Read-Only)

- Implement connector for primary ERP:
  - Suppliers, items, invoices, payments, projects (read-only).
- Implement initial **full-load** ingestion job:
  - Map ERP entities into canonical tables.
- Implement simple `erp_sync_state` tracking (per entity type).

### E3.2 – Excel/SharePoint Ingestion

- Decide initial Excel sources (e.g., main price list, supplier contact sheet).
- Implement configuration for Excel mappings:
  - Workbook path/ID, sheet name, column-to-field mapping.
- Implement scheduled job:
  - Read Excel via Graph API (or local path).
  - Create/update `PriceRecord` and/or `Supplier` records.

### E3.3 – Document Ingestion

- Implement registration of documents:
  - Track metadata in `document` table (file name, type, doc type, links).
- Integrate Azure Document Intelligence for sample invoices:
  - Extract key fields and text for indexing (store as JSON).
- Create an initial Azure AI Search index for invoice/contract text.

---

## 5. Epic E4 – Domain Services & APIs

### E4.1 – Supplier Service

- Implement `SupplierService` with:
  - Supplier search by name/code/alias.
- Implement `SupplierController`:
  - `GET /api/v1/suppliers/search`.
- Unit tests for service and controller.

### E4.2 – Price Service

- Implement `PriceService` with:
  - Latest prices for given item.
  - Optional filtering by supplier/project.
- Implement `PriceController`:
  - `POST /api/v1/prices/last`.

### E4.3 – Invoice Service

- Implement `InvoiceService` with:
  - `findInvoiceStatus(invoiceNumber, supplier?)`.
  - `findUnpaidInvoices(filter)`.
- Implement `InvoiceController`:
  - `GET /api/v1/invoices/{invoiceNumber}/status`.
  - `POST /api/v1/invoices/unpaid`.

### E4.4 – Payroll Service (Summary Only)

- Implement `PayrollService`:
  - Summaries by period and project/site.
- Implement `PayrollController`:
  - `POST /api/v1/payroll/salary-summary`.
- Enforce strict RBAC.

### E4.5 – Document Service

- Implement `DocumentService`:
  - Get document metadata and signed URLs.
- Implement `DocumentController`:
  - `GET /api/v1/documents/{documentId}`.

---

## 6. Epic E5 – AI Orchestration & LLM Integration

### E5.1 – Azure OpenAI Client

- Wrap Azure OpenAI REST API in a client bean.
- Support:
  - Chat completions with tools/function calling.

### E5.2 – Tool Registry & DTOs

- Define tool DTOs and interfaces for:
  - `supplier_lookup`, `price_lookup`, `invoice_status`,
  - `unpaid_invoices_filter`, `payroll_salary_summary`.
- Implement a registry that maps tool names to Java implementations.

### E5.3 – Chat Orchestrator

- Implement `ChatOrchestratorService`:
  - Build system prompt and tool schema JSON.
  - Call Azure OpenAI for tool selection.
  - Validate and execute tools.
  - Call Azure OpenAI for answer composition.
- Implement `ChatController`:
  - `POST /api/v1/chat/query`.

### E5.4 – Safety & Guardrails

- Implement:
  - Maximum number of tool calls per query.
  - Timeouts for tools and LLM calls.
- Implement fallback behavior:
  - When tools return no/ambiguous data, instruct LLM to say so clearly.

---

## 7. Epic E6 – Frontend (Chat + Views)

### E6.1 – Frontend Scaffold

- Create React+TS app with:
  - Routing.
  - Auth with Azure AD (MSAL or similar).

### E6.2 – Chat UI

- Implement `ChatPanel`:
  - Input box with send button.
  - Message list with:
    - User and assistant messages.
    - Answer text.
    - Source list (clickable).

### E6.3 – Structured Screens

- **Invoice status lookup page**:
  - Form for invoice number and optional supplier.
  - Table showing invoice status and payments.

- **Unpaid invoices view**:
  - Filters for supplier, project, ageing, min amount.
  - Table of results with links to details.

### E6.4 – Integration with Backend

- Configure base API URL and auth token handling.
- Connect chat and structured views to backend endpoints.

---

## 8. Epic E7 – Observability & Governance

### E7.1 – Logging & Metrics

- Configure structured logging with correlation IDs.
- Expose basic metrics:
  - Requests per endpoint.
  - Latency for domain services and LLM calls.

### E7.2 – Audit Logging

- Log:
  - User ID, roles.
  - Query text.
  - Tools called.
  - Data sources accessed (ids only).

### E7.3 – Basic Admin View (Optional in Phase 1)

- Simple internal page for:
  - Ingestion status per source.
  - Recent errors.

---

## 9. Epic E8 – Pilot & Evaluation

### E8.1 – Internal Benchmark

- Build a dataset of ~50–100 questions from:
  - Accounts, procurement, payroll, PMs.
- For each question, define:
  - Expected answer.
  - Expected sources.

### E8.2 – Automated Evaluation

- Write scripts (Python or Java) to:
  - Run benchmark questions against `/chat/query`.
  - Record answers, citations, response times.

### E8.3 – Pilot Rollout

- Select 5–10 users from accounts/procurement as pilot group.
- Run for 4–6 weeks.
- Collect feedback:
  - Usefulness.
  - Accuracy.
  - Missing use cases.

### E8.4 – Phase 2 Planning

- Refine backlog for anomaly detection and drawing/contract intelligence based on pilot outcomes.

