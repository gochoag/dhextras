---
version: 1
slug: "001-flujo-principal-y-lotes-v2-index-html-4d15cd76"
primary_target: "design/2026-12-15_PROTO-001_flujo-principal-y-lotes/v2/index.html"
related_targets: []
---

# Surface Brief: PROTO-001 v2 Simplified Senior Worker + Distinct Superadmin Console (DH Extras)

- **Mode:** Operate (native Android Material Design 3 prototype evaluated locally in `design/`)
- **Target:** `design/2026-12-15_PROTO-001_flujo-principal-y-lotes/v2/index.html`
- **Design Read:** Reading this as: Mobile Android Operate utility prototype for agricultural field workers over 50 and a distinct Superadmin console, in a daylight-only high-contrast Material Design 3 language (agricultural green for Hours, harvest earth ochre for Days, deep slate for Superadmin), permanently scaled at 130% legibility, dial ENERGY 1 / RHYTHM 2 / MOTION 1.
- **Unresolved product decisions:** Final boss-report message layout and final app logo/icon (plain text mark "DH Extras" used as honest placeholder).

## Direction contract

- **THESIS:** Two cleanly separated in-APK experiences sharing one Material Design 3 visual grammar: an ultra-calm, low-text daylight ledger for workers over 50 (single `Hoy` date button, frequent-lot clutter removed, direct `Agrega el lote` letter-to-keypad entry, `Enviar al jefe` anchored below the ledger, and strict current/past/future month gating) paired with a completely distinct deep-slate Superadmin console with multi-criteria filters (worker, month, section, lot search), permanent worker ownership badges on every card and editor, and past-month correction capability.
- **OWN-WORLD:** Daylight-only high-contrast Material Design 3 (`Claro solar`, zero dark mode) natively scaled at 130% typography with `Atkinson Hyperlegible Next` (`400`/`500`/`700`, `tabular-nums`, slashed zeros): Hours in agricultural green (`#14532D` / `#CBE8D2` on `#F6F8F4`), Days in harvest earth ochre (`#7C3F00` / `#FDE2C4` on `#FAF7F2`), and Superadmin in deep slate (`#1B2A38` header / `#1F3A52` primary / `#DCE6F0` containers on `#F3F6F9`), reinforced by 1.5px-2px borders, `>= 48px` touch targets, and authored 2px SVG icons on every action.
- **STORY:** Workers see only the current month's big `+ Anotar` action, their chronological `DD/MM/YYYY LOTE ...` entries, and `Enviar al jefe` at the bottom; tapping a past month becomes read-only with boss-report access, while tapping a future month shows `Este mes todavía no llega, <usuario>` with a button back to the current month. Superadmins enter an unmistakably different dark-slate console where every record carries both the worker owner pill and section badge, filters slice by worker/month/section/lot, and corrections work across past months too.
- **FIRST VIEWPORT:** Inside a 390x844 Android Material 3 canvas (with compact external traceability panel showing `PROTO-001`, `2026-12-15`, `v2` and only screen/role/state/reminder controls), workers see the Top App Bar, single focal `+ Anotar` button, literal entries, `Enviar al jefe` below the list, and 3-tab bottom nav (`Horas`, `Días`, `Alertas`); Superadmins see the deep-slate `Administrador` header, organized filters, `+ Agregar registro`, owner-badged cards, and dedicated 3-tab admin bottom nav (`Registros`, `Trabajadores`, `Cuenta`).
- **FORM:** Code-led Operate mobile prototype, position 1, `seed: none (pinned)` ("solo 130%", "solo claro solar", "enviar al jefe abajo", "un boton Hoy", "Agrega el lote", "superusuario diseño diferente con filtros y titularidad clara").
- **FINISH:** unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
