[简体中文](README.md) | **English**

## Preview and import a review ledger

Open /operations.html and expand the CSV panel after signing in. Columns in this project's template: id, orderQty, completedQty, batchSize, cycleMinutes, setupMinutes, availableMinutes.

Download the empty template or the example. Save UTF-8 CSV with a header (reordering is supported). Keep identifiers and decimals as text; use YYYY-MM-DD dates and the listed option codes. Files are limited to 1 MiB and 100 items after merging. The output report is not the input template.

Append refuses existing IDs. Merge uses a case-insensitive ID to update rows or add new ones, preserving unmentioned records. Replace removes absent rows. Check the insert/update/unchanged/removal preview first. Any error blocks the entire import. Download the issue list and correct the source file before trying again.

Confirm destructive changes explicitly. Evaluation is separate; a pinned baseline survives import. Undo restores the previous rows only before further edits or a date change. Reloading or ending the session clears the preview and undo buffer. Files are parsed locally. Running calculations sends business fields to the authenticated service but never posts a transaction. Protect downloaded files. See [ledger-import.js](frontend/public/ledger-import.js).

## Shop floor: release, pause, report and verify

Back up MySQL before applying Flyway V2__report_receipts.sql and releasing the API and client together. A planner can hold or resume a released or running work order under Plan orders. Changes require reasons and a matching revision. The latest 100 state changes show account, timestamp and reason. Closing is driven by accepted output, not by the planner control. Paused and completed jobs are read-only on the shop floor.

Operators open the shop floor, select an assigned work order, enter the operation, elapsed minutes, accepted and rejected quantities, then confirm the preview. Defects alone may be recorded but never increment accepted output. Retrying the same work submission reuses its request number and original payload; changing the payload or starting from an obsolete order returns 409. Pagination shows 20 reports per page. Scope applies to orders, equipment and inspection metrics. The daily plan metric uses due dates; completion and yield span all visible orders. Legacy items without historical snapshot fields display a dash.

POST /api/shopfloor/work-orders/{id}/reports with a new 32-character lowercase hexadecimal Idempotency-Key and current expectedRevision. GET the same URL with ?page=1 for the ledger. Clients omitting both values use legacy mode with no replay guarantee. The offline demo does not post production data. Test with mvn test and node --test test/production.test.mjs.

## APS · Period-to-period exception review

**Shared workstations:** Select **结束本次核算** to clear inputs, baseline, results and credentials from this tab. This does not log out of the main application. Access denial also clears the workspace. Remove any downloaded files separately.

On `/operations.html`, evaluate a batch, pin it, edit the current inputs and evaluate again. Compare by case-insensitive ID and export filtered metric changes as CSV. A missing row is not a resolution. Authenticated POST `/api/operations-review/movement` takes two evaluation inputs (baseline, current), re-evaluates both under the installed rules and never writes business data. Combined limit: 256 KiB, subject to parser limits. Baselines are held only in page memory.

**Input evidence.** Compare matched IDs by normalized input values independently of the decision and computed metrics. Each change includes `inputState` and `inputChanges`. Use ID, input status and decision movement together. CSV labels input vs output and uses current minus baseline for decimal differences. Dates are displayed separately. These are observations, not proof of causation.

## Update: business batch validation

An authenticated CSV preflight workspace now validates the project-specific contract, duplicate business keys and cross-field rules. It reports physical row numbers, supports templates, and escapes spreadsheet formulas on export. Decimal values remain strings. This is read-only: it does **not** import records, approve transactions or certify the complete application for production. See [the field contract and API guide](docs/BATCH-PREFLIGHT.md).

# ZhuaTech APS

> A source-available enterprise project by [ZhuaTech](https://www.zhuatech.cn/en.html) for manufacturing planning, execution, quality, and traceability.

ZhuaTech APS provides a practical, self-hosted foundation for manufacturing planning, execution, quality, and traceability. It is designed for manufacturing planners, production teams, quality teams, and plant managers, with clear business records, controlled workflows, operational visibility, and auditable actions.

This repository is intended for learning, technical evaluation, and non-commercial collaboration. The included implementation, tests, database resources, and container configuration provide a reproducible starting point for further enterprise adaptation.

**Search topics:** enterprise aps, self-hosted aps, Java Spring Boot enterprise software, digital transformation.


## Update: Batch processing and setup capacity

This release adds an authenticated, structured batch workspace at `/operations.html`, backed by project-specific deterministic calculations, explicit validation, explainable decisions, and CSV/JSON exports. Decimal values are preserved exactly; no external model call is made.

Results are **read-only decision support**, not approvals or posted transactions. The feature does not send payments, sign contracts, destroy records, or control devices, and does not certify the whole application for production. See [the calculation contract and API guide](docs/OPERATIONS-REVIEW.md).
## Solution Overview

- **Primary users:** Manufacturing planners, production teams, quality teams, and plant managers.
- **Deployment model:** Self-hosted, with container-based local deployment where supported.
- **Governance baseline:** Role-aware operations, validation, approval boundaries, exception handling, and auditability.
- **Production boundary:** Review security, identity, backup, observability, capacity, and compliance controls before production use.

## Business Coverage

- **Work Center** — Manage work center with ownership, validation, and explicit lifecycle states.
- **User** — Coordinate user through controlled workflows and approval gates.
- **Work Order** — Track work order metrics, exceptions, deadlines, and follow-up actions.
- **Operation Report** — Preserve operation report evidence in searchable, traceable operational history.
- **Inspection** — Expose inspection in role-aware user and administration workspaces.
- **Equipment** — Connect equipment to external systems through configurable integration boundaries.

## Implementation Stack

**Technology stack:** Java 21 · Spring Boot · Vue 3 · Vite · MySQL 8 · Docker Compose

### Repository Layout

- `backend/` — Java backend, domain services, APIs, validation, and automated tests
- `frontend/` — responsive user and administration interfaces
- `deploy/` — deployment and operations resources
- `docs/` — architecture, operations, screenshots, and supporting documentation
- `compose.yaml` — local multi-service orchestration

## Local Deployment

```bash
docker compose up -d --build
```

- Review `compose.yaml` before changing published ports, storage paths, or production credentials.

## Verification

Run the checks supported by this repository before changing or deploying it:

```bash
cd backend && mvn test
cd frontend && npm ci && npm run build
```

## Interface Preview

### Aps Schedule Board

![Aps Schedule Board](docs/images/aps-schedule-board.png)

### Aps Order Plan

![Aps Order Plan](docs/images/aps-order-plan.png)

### Aps Shopfloor Feedback

![Aps Shopfloor Feedback](docs/images/aps-shopfloor-feedback.png)

## Security and Production Readiness

- Never commit real passwords, API keys, tokens, certificates, customer data, or production connection strings.
- Replace all local demonstration credentials and secrets before deployment.
- Apply least privilege, tenant isolation, backup and restore drills, monitoring, rate limiting, and vulnerability management.
- Please report security issues privately through the contact channels below instead of publishing sensitive details.

## Usage and Commercial Licensing

Copyright © 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd.

This project is a publicly available source edition intended solely for personal learning, technical research, and non-commercial communication. Commercial use, paid delivery, resale, hosted commercial services, and commercial derivative distribution require prior written authorization from the copyright holder.

Third-party dependencies remain subject to their respective licenses. Review the repository `LICENSE` and `NOTICE` files before use.

## Commercial Licensing and Enterprise Services

For commercial licensing, private deployment, enterprise customization, software outsourcing, implementation services, FDE outsourcing, OPC technical support, or AI transformation consulting, contact ZhuaTech:

- Email: [han@zhuatech.cn](mailto:han@zhuatech.cn)
- Email: [jack@zhuatech.cn](mailto:jack@zhuatech.cn)
- [WhatsApp: +86 17521234993](https://wa.me/8617521234993)
- Website: [https://www.zhuatech.cn/en.html](https://www.zhuatech.cn/en.html)

## About ZhuaTech

[ZhuaTech](https://www.zhuatech.cn/en.html) is operated by Shanghai Rujing Zhihua Information Technology Co., Ltd. We support small and medium-sized enterprises with digital transformation, AI adoption, enterprise software implementation, custom development, software project outsourcing, FDE services, OPC integration, and long-term technical support.
