## ConstructIQ – Canonical Data Model (Phase 1)

This document describes the initial canonical data model used by ConstructIQ for Phase 1. The goal is to normalize data from multiple sources (ERP, Excel, PDFs) into a **stable schema** that the AI and domain services can trust.

---

## 1. Design Principles

- **Single source of truth per concept**
  - Each business concept (Supplier, Item, Invoice, etc.) has a canonical representation.
  - External systems (ERP, Excel, etc.) are mapped into this representation via ingestion jobs.

- **Traceability**
  - Every canonical record stores **source metadata**:
    - Which system it came from.
    - Identifiers in that system (e.g., ERP codes, file paths).

- **Extensibility**
  - Fields are chosen to support current Phase 1 use cases, with room for future expansion.

---

## 2. Core Entities

### 2.1 Supplier

Represents a supplier in a normalized way across systems.

Key fields:

- `supplier_id` (UUID, PK)
- `erp_supplier_code` (string, not null)
- `name` (string, not null)
- `aliases` (JSON array of strings)
- `contact_name` (string)
- `phone` (string)
- `email` (string)
- `address` (text)
- `payment_terms` (string)
- `tax_id` (string)
- `active_flag` (boolean)
- `source_system` (string, e.g., `ERP1`)
- `created_at`, `updated_at` (timestamp)

Use cases:

- Supplier search and contact lookup.
- Joining with invoices and payments.

---

### 2.2 Item

Represents materials/services purchased or billed.

Key fields:

- `item_id` (UUID, PK)
- `erp_item_code` (string, not null)
- `description` (text, not null)
- `unit_of_measure` (string, e.g., `m3`, `ton`, `hr`)
- `category` (string, optional)
- `source_system` (string)
- `created_at`, `updated_at`

Use cases:

- Price lookup for items.
- Aggregations by item/category.

---

### 2.3 PriceRecord

Represents a specific price for an item from a supplier at a point in time.

Key fields:

- `price_record_id` (UUID, PK)
- `item_id` (FK → `item`)
- `supplier_id` (FK → `supplier`)
- `unit_price` (numeric)
- `currency` (string, e.g., `USD`)
- `unit_of_measure` (string)
- `effective_date` (date)
- `expiry_date` (date, optional)
- `source_type` (string: `ERP_PO`, `ERP_INVOICE`, `EXCEL`, `PDF_QUOTE`)
- `source_system` (string)
- `source_reference` (JSON):
  - ERP example: `{ "poNumber": "PO-2025-00123", "lineId": "10" }`
  - Excel example: `{ "fileId": "file_123", "sheet": "Prices", "row": 10 }`
- `created_at`, `updated_at`

Use cases:

- Last price lookup.
- Price trend analysis (later phase).

---

### 2.4 Project

Represents a construction project or job.

Key fields:

- `project_id` (UUID, PK)
- `project_code` (string, not null)
- `name` (string, not null)
- `location` (string)
- `status` (string: `PLANNED`, `ACTIVE`, `CLOSED`, etc.)
- `source_system` (string)
- `created_at`, `updated_at`

Use cases:

- Filtering invoices and payroll by project.
- Linking to documents and drawings.

---

### 2.5 Invoice

Represents a supplier invoice.

Key fields:

- `invoice_id` (UUID, PK)
- `invoice_number` (string, not null)
- `supplier_id` (FK → `supplier`)
- `project_id` (FK → `project`, nullable)
- `invoice_date` (date, not null)
- `due_date` (date)
- `total_amount` (numeric)
- `tax_amount` (numeric)
- `currency` (string)
- `status` (string: `OPEN`, `PARTIAL`, `PAID`, `VOID`)
- `source_system` (string)
- `source_document_id` (FK → `document`, nullable)
- `created_at`, `updated_at`

Use cases:

- Invoice status lookup.
- Unpaid invoice listing.
- Linking to scanned PDFs.

---

### 2.6 Payment

Represents a payment transaction.

Key fields:

- `payment_id` (UUID, PK)
- `supplier_id` (FK → `supplier`)
- `payment_date` (date, not null)
- `amount` (numeric)
- `currency` (string)
- `payment_ref` (string)
- `bank_account` (string, optional)
- `source_system` (string)
- `created_at`, `updated_at`

Use cases:

- Determining whether an invoice is paid.
- Cash outflow analysis (later).

---

### 2.7 InvoicePaymentLink

Join table linking invoices to payments (to support partial payments).

Key fields:

- `invoice_id` (FK → `invoice`)
- `payment_id` (FK → `payment`)
- `amount_applied` (numeric)

Composite primary key: `(invoice_id, payment_id)`.

Use cases:

- Detailed invoice payment breakdown.
- Handling partial and multi-invoice payments.

---

### 2.8 PayrollSummary (Phase 1)

Aggregated salary costs for a period and project/site. Phase 1 intentionally **does not** store per-employee payroll details unless necessary, to reduce sensitivity in the core DB.

Key fields:

- `payroll_summary_id` (UUID, PK)
- `period` (string, e.g., `2025-01`)
- `project_id` (FK → `project`, nullable)
- `site_id` (UUID, nullable)
- `site_name` (string)
- `total_gross` (numeric)
- `total_net` (numeric)
- `employee_count` (integer)
- `source_system` (string)
- `created_at`, `updated_at`

Use cases:

- “Show salary summary for site workers in January.”
- High-level payroll reporting in AI answers.

---

### 2.9 Document

Represents a stored document and its primary relationships.

Key fields:

- `document_id` (UUID, PK)
- `file_name` (string)
- `file_type` (string: `PDF`, `EXCEL`, `WORD`, etc.)
- `doc_type` (string: `INVOICE`, `CONTRACT`, `SUPPLIER_FORM`, `BOQ`, etc.)
- `blob_uri` (string; Azure Blob or SharePoint link)
- `source_system` (string)
- `project_id` (FK → `project`, nullable)
- `supplier_id` (FK → `supplier`, nullable)
- `invoice_id` (FK → `invoice`, nullable)
- `created_at`, `updated_at`

Use cases:

- Linking invoices to their PDFs.
- Surfacing contracts and BOQ documents for RAG.

---

## 3. Relationships Overview

High-level ER-style view (simplified):

```text
Supplier (1) ---- (N) Invoice (1) ---- (N) InvoicePaymentLink (N) ---- (1) Payment
   |                   |
   |                   +---- (N) Document (INVOICE PDFs)
   |
   +---- (N) PriceRecord

Project (1) ---- (N) Invoice
Project (1) ---- (N) PayrollSummary
Project (1) ---- (N) Document (CONTRACTS, BOQ, DRAWINGS metadata)

Item (1) ---- (N) PriceRecord
```

---

## 4. Source System Mapping

Each canonical entity includes references back to source systems via:

- `source_system` – a short code (e.g., `ERP1`, `ERP2`, `SHAREPOINT`, `EXCEL_PRICE_MAIN`).
- `source_reference` (where appropriate) – a JSON blob with:
  - ERP primary keys (invoice id, payment id).
  - File paths and sheet/row numbers.
  - URLs or document IDs.

Example `PriceRecord.source_reference`:

```json
{
  "sourceType": "EXCEL",
  "fileId": "file_123",
  "filePath": "/Shared/PriceList.xlsx",
  "sheet": "Concrete",
  "row": 10
}
```

This allows ConstructIQ to:

- Show precise citations in AI answers.
- Support drill-down from answers to original records and files.

---

## 5. Why This Model Matters for AI Reliability

- **Consistent answers**:
  - Rather than querying multiple systems ad hoc, the AI interacts with a **single, clean schema**, reducing discrepancies.

- **Deterministic behavior**:
  - Structured queries (SQL) for key questions:
    - “Has invoice X been paid?”
    - “What is the last price of item Y?”
  - Rely less on fuzzy document search for numeric/ID-based facts.

- **Explainability**:
  - Because of the explicit schema and relationships, we can easily produce:
    - Payment breakdowns.
    - Links to documents.
    - Clear reasoning steps.

- **Extensibility**:
  - Later, additional entities (e.g., BOQ items, contracts, drawings, quote/PO) can be added **without breaking** Phase 1 use cases.

---

## 6. Future Extensions (Beyond Phase 1)

Later phases are expected to add:

- `Contract` table linking to contract documents.
- `BOQItem` table for bill-of-quantities entries.
- `Drawing` table for drawing metadata and revisions.
- More granular payroll/employee tables (if required and allowed).

These will follow the same principles:

- Normalized keys.
- Source references.
- Clear relationships.

