## ConstructIQ – AI Orchestration and Tooling

This document explains how the **AI layer** in ConstructIQ works: how Azure OpenAI, domain tools, and retrieval are combined to provide **source-grounded, auditable answers**.

---

## 1. Goals

- Use the LLM **as an orchestrator and explainer**, not as the source of facts.
- Ensure all answers:
  - Are based on **tool outputs and retrieved documents**.
  - Include **citations** and **confidence**.
  - Respect **role-based access control**.

---

## 2. Key Components

- **ChatOrchestratorService**
  - Entry point for chat queries.
  - Builds prompts and tool schemas.
  - Manages interaction with Azure OpenAI.

- **Tool Registry**
  - Registry of internal tools (functions) the LLM can “call”.
  - Tools map to domain services:
    - Supplier lookup, price lookup, invoice status, unpaid invoices, payroll summary.

- **Domain Services**
  - Implement actual data access and business logic over canonical DB and external systems.

- **Azure OpenAI (LLM)**
  - Interprets user queries.
  - Decides which tools to call and in what order.
  - Composes final natural-language answers and tables.

---

## 3. Request Flow

### 3.1 High-Level Sequence

```text
1. User sends query to /api/v1/chat/query.
2. ChatOrchestratorService:
   a. Validates user identity and roles.
   b. Builds system prompt and tool definitions.
   c. Sends prompt + tools + user query to Azure OpenAI.
3. Azure OpenAI:
   a. Parses the user query.
   b. Selects a tool (or tools) and arguments.
   c. Returns a tool call request.
4. Backend:
   a. Validates tool call (RBAC, argument sanity).
   b. Invokes domain service(s).
   c. Collects structured results.
5. Backend calls Azure OpenAI again with:
   - The original question.
   - Tool results (as JSON).
   - Instructions to produce answer + citations.
6. Azure OpenAI produces the final answer.
7. Backend wraps answer + metadata into a response JSON and returns to frontend.
```

---

## 4. System Prompt (Conceptual)

The **system prompt** instructs the model on ConstructIQ’s rules. Conceptually:

> - You are ConstructIQ, an internal construction finance and document intelligence assistant.  
> - Your job is to help users from accounts, procurement, payroll, and project teams answer questions about suppliers, prices, invoices, payments, payroll summaries, and related documents.  
> - You must only use the information provided via tools and retrieved documents. Do not answer from your own general knowledge about the company.  
> - Always show which tools and sources you used by providing structured citations.  
> - If the information is missing, conflicting, or low-confidence, clearly state this and suggest next steps.  
> - Respect role-based restrictions: for example, non-payroll users should not see individual salary data.  
> - Prefer concise answers with tables where appropriate.

The actual implementation will be more detailed and include explicit examples and negative examples.

---

## 5. Tool Definitions (Conceptual)

### 5.1 Example: InvoiceStatusTool

**Name**: `invoice_status`

**Description**: “Look up the status and payment details of a supplier invoice by invoice number (and optionally supplier).”

**Input schema (JSON-like):**

```json
{
  "type": "object",
  "properties": {
    "invoiceNumber": { "type": "string" },
    "supplierName": { "type": "string", "nullable": true }
  },
  "required": ["invoiceNumber"]
}
```

**Output (simplified conceptual shape):**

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
    },
    {
      "type": "PDF",
      "docId": "doc_123",
      "page": 1
    }
  ],
  "dataAsOf": "2025-07-20T02:00:00Z"
}
```

### 5.2 Other Tools (Phase 1)

- `supplier_lookup`
  - Inputs: `query` (name/code).
  - Outputs: list of suppliers with contact info and IDs.

- `price_lookup`
  - Inputs: `itemCode` or `description`, optional `supplierId`, `limit`.
  - Outputs: latest `PriceRecord`s.

- `unpaid_invoices_filter`
  - Inputs: `minAmount`, `projectId`, `supplierId`, `ageingBuckets`.
  - Outputs: list of unpaid invoice summaries.

- `payroll_salary_summary`
  - Inputs: `period`, optional `projectId`, `groupBy`.
  - Outputs: aggregated payroll summaries.

Each tool has:

- A clear description for the model.
- A strict JSON schema.
- RBAC rules enforced by the backend code.

---

## 6. Role-Based Safeguards in Tool Execution

Before executing any tool:

1. The orchestrator resolves the **current user** and roles from the JWT.
2. It checks the requested tool against a **policy matrix**, for example:
   - `supplier_lookup`: allowed for all roles.
   - `price_lookup`: allowed for accounts, procurement, PM, auditors.
   - `payroll_salary_summary`: allowed only for payroll and certain finance roles.
3. If not allowed:
   - The tool call is rejected.
   - The LLM is told that this operation is forbidden and must respond accordingly (“You are not authorized to view payroll data.”).

This ensures the model cannot “bypass” access control by asking for forbidden data in different words.

---

## 7. Retrieval-Augmented Generation (RAG) for Documents

For document questions (contracts, invoices, supplier docs):

1. **Identify relevant document(s)**:
   - Either explicitly (user provides/chooses doc).
   - Or implicitly (search by supplier/project/type).
2. **Retrieve text snippets**:
   - Use Azure AI Search to find top-k sections/chunks based on the question and metadata.
3. **Constrained question answering**:
   - Pass only those chunks into Azure OpenAI with a constrained prompt:
     - “Answer using only this text. If the answer is not present, say you cannot find it. Do not guess.”
4. **Return citation-rich answers**:
   - Include document id, page numbers, and snippet references in the answer payload.

This pattern is used for:

- Payment terms in subcontract PDFs.
- Contract clauses (LDs, warranties, retentions).
- Text-heavy supplier documents (onboarding forms, T&Cs).

---

## 8. Handling Ambiguity and Missing Data

The orchestrator and prompts must explicitly instruct the model to:

- **Ask clarifying questions** when:
  - Multiple suppliers match “ABC”.
  - Multiple projects match the query.
- **Signal uncertainty** when:
  - No records are found.
  - Conflicting records exist (e.g., duplicate invoices with different statuses).

Example behavior:

- “I found multiple suppliers matching ‘ABC’: ABC Concrete Ltd and ABC Aggregates. Which one do you mean?”
- “I could not find invoice INV-999 in the latest data snapshot. Please confirm the invoice number or check directly in the ERP.”

---

## 9. Logging and Audit

For every chat interaction, the backend logs:

- `userId`, roles.
- Raw question text (subject to privacy policies).
- Tools called and their parameters (sanitized).
- Data sources hit (entity ids, not full record contents).
- Final answer metadata (not necessarily full text).

These logs are used to:

- Reconstruct how an answer was obtained (for audits).
- Diagnose failures or incorrect answers.
- Improve prompts and tool design over time.

---

## 10. Future Enhancements

Later phases can extend orchestration with:

- **Specialized sub-agents**:
  - Finance agent, payroll agent, contract agent, drawing agent.
  - Each with its own tool set and prompt.
- **Multi-step workflows**:
  - E.g., summarize unpaid invoices, then suggest accruals.
  - Draft emails or ERP entries for human review (no auto-commit).
- **Anomaly detection integration**:
  - Tools that surface anomalies from ML models.
  - LLM explains the anomalies and suggests actions.

The core pattern remains: **LLM as orchestrator + explainer on top of verified tools and data**.

