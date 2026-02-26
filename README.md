## ConstructIQ

ConstructIQ is an internal, AI-powered **construction finance and document intelligence copilot**. It helps accounts, finance, procurement, payroll, and project teams answer questions like:

- **“What was the last price we paid for item X?”**
- **“Has invoice INV-882 been paid, and when?”**
- **“Show unpaid supplier invoices over amount 50,000.”**
- **“What are the payment terms in this subcontract PDF?”**
- **“Which drawing revision is linked to BOQ item Y?”**

All answers are **source-grounded**, with links back to ERP records, Excel sheets, and documents, and respect strict **role-based access control**.

---

## High-Level Architecture

ConstructIQ is built as a **Java/Spring Boot backend + React/TypeScript frontend**, with Azure services for AI, search, and document processing:

- **Frontend**
  - React + TypeScript SPA
  - Chat UI and structured search screens (invoice status, unpaid invoices, price lookup)
  - Auth via Azure AD (OpenID Connect)

- **Backend (Core)**
  - Java 21 + Spring Boot 3
  - REST APIs for chat, domain lookups, and admin
  - Orchestrator that drives Azure OpenAI in a **tools-based** pattern
  - Domain services (supplier, price, invoice, payroll, documents)

- **AI & Search**
  - Azure OpenAI (GPT-family) for:
    - Intent understanding
    - Tool selection
    - Natural-language answer generation
  - Azure AI Search for hybrid (BM25 + vector) retrieval over:
    - Contracts, invoices, supplier docs, BOQ/spec PDFs

- **Data & Storage**
  - PostgreSQL (canonical finance/ops model)
  - Azure Blob Storage for raw documents and snapshots
  - Azure AI Document Intelligence for OCR and invoice/contract extraction

- **Integration & Ingestion**
  - ERP connectors (read-only) for suppliers, items, invoices, payments
  - Excel/SharePoint ingestion via Microsoft Graph
  - Azure Service Bus for ingestion and sync jobs

---

## Project Structure (Initial)

Top-level layout:

```text
ConstructIQ/
  README.md
  docker-compose.yml
  docs/
    architecture.md
    backend-services.md
    data-model.md
    ai-orchestration.md
    phase1-backlog.md
  backend/
    constructiq-api/
      build.gradle
      settings.gradle
      Dockerfile
      src/main/java/com/constructiq/api/ConstructIqApiApplication.java
      src/main/resources/application.yml
  frontend/
    Dockerfile
    package.json
    tsconfig.json
    vite.config.ts
    index.html
    src/
      main.tsx
      App.tsx
      components/
        ChatPanel.tsx
        Sidebar.tsx
```

> **Note:** This is an initial skeleton, focused on Phase 1 (read-only assistant for accounts and procurement). Additional services (ingestion, admin portal, more microservices) can be added under `backend/` and `docs/` as the system evolves.

---

## Getting Started (High-Level)

### Prerequisites

- Java 21+
- Gradle 8+ (CLI or wrapper)
- Node.js 20+ and npm or pnpm
- Docker / Docker Desktop (for local DB/cache)

### High-Level Run Steps

1. **Backend**
   - Configure database and Azure/OpenAI credentials in `backend/constructiq-api/src/main/resources/application.yml`.
   - Build and run:
     - `cd backend/constructiq-api`
     - `gradle bootRun`

2. **Frontend**
   - `cd frontend`
   - `npm install`
   - `npm run dev`

3. Open the frontend in a browser at the URL shown by the dev server and log in via Azure AD.

---

## Running with Docker

For a self-contained stack (Postgres + API + UI):

1. From the project root:

   ```bash
   docker compose up --build
   ```

2. Once started:

   - Backend API: `http://localhost:8080`
   - Frontend UI: `http://localhost:8081`

Docker Compose will:

- Start a Postgres 16 instance with database `constructiq` (user/password `constructiq`).
- Build and run the Spring Boot API container (`backend/constructiq-api/Dockerfile`).
- Build and run the React frontend as a static site behind Nginx (`frontend/Dockerfile`).

Detailed setup, module descriptions, and backlog are in the `docs/` folder.

---

## Documentation

- `docs/architecture.md` – Overall architecture, components, and data flows.
- `docs/backend-services.md` – Backend service responsibilities and APIs.
- `docs/data-model.md` – Canonical entities (Supplier, Item, PriceRecord, Invoice, Payment, Payroll, etc.).
- `docs/ai-orchestration.md` – How Azure OpenAI, tools, and retrieval work together.
- `docs/phase1-backlog.md` – Concrete epics and stories for the Phase 1 MVP.

These documents are intended for architects and senior engineers to reason about the system, extend it, and keep design decisions explicit.

