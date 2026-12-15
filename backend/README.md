# Backend (`backend/`)

Bun + TypeScript REST API structured with Hexagonal / Clean Architecture (`src/modules/<module>/` + `src/shared/`), multi-stage `Dockerfile` compliant with Tecnomovil VPS rules (`user 10001:10001`, `read_only`, port `8000`, `/health` without DB queries), and automated tests.

Implementation begins after design prototype approval.
