---
version: 1
slug: "001-flujo-principal-y-lotes-v1-index-html-07f750cd"
primary_target: "design/2026-12-15_PROTO-001_flujo-principal-y-lotes/v1/index.html"
related_targets: []
---

# Surface Brief: PROTO-001 Main Mobile Prototype (DH Extras)

- **Mode:** Operate (native Android Material Design 3 prototype evaluated locally in `design/`)
- **Target:** `design/2026-12-15_PROTO-001_flujo-principal-y-lotes/v1/index.html`
- **Design Read:** Reading this as: Mobile Android Operate utility prototype for agricultural field workers over 50 and a superadmin, in a high-contrast Material Design 3 agricultural green language, dial ENERGY 1 / RHYTHM 2 / MOTION 1.
- **Unresolved product decisions:** Final boss-report message layout and final app logo/icon (plain text mark "DH Extras" used as honest placeholder).

## Direction contract

- **THESIS:** A daylight-readable agricultural field ledger that turns error-prone lot code typing (`A10-B20-C02`) into one-tap recent chips and a guided letter-plus-keypad builder, keeping Horas extras and Días extras structurally and chromatically impossible to confuse. Refuses cluttered multi-card dashboards, tiny icon-only controls, eyebrow kickers, and free-text hyphen inputs.
- **OWN-WORLD:** Material Design 3 tuned for outdoor sunlight (`#F6F8F4` field-tinted off-white ground, `#FFFFFF` crisp elevated surfaces, `#111C12` forest charcoal ink, `#14532D` agricultural deep green for Horas extras and primary CTAs, `#7C3F00` harvest earth ochre with warm `#FAF7F2`/`#F3EBE1` neutrals for Días extras, paired with a full AAA-verified high-contrast dark night scheme `#0F1610`/`#6EE798` for Hours and `#17130E`/`#FBBF77` for Days), Atkinson Hyperlegible Next with `tabular-nums`, deliberate 1.5px-2px borders, 48-62px touch targets, and authored 2px Material-weight SVG icons always paired with explicit Spanish labels.
- **STORY:** The worker opens DH Extras, immediately tells whether they are in Horas extras (green) or Días extras (harvest earth), taps the single prominent action button, selects Hoy/Ayer/Otra fecha, taps recent lot chips or Letter (`A-Z` without `Ñ`) + 2 digits (`01-99`), verifies the literal preview `15/12/2026 LOTE A10-B20-C02`, saves with immediate Undo and plain-Spanish backup feedback, and prepares a clean list to send to their boss. Superadmin gets one extra Gestión tab inside the same APK to create workers, reset passwords, and correct entries.
- **FIRST VIEWPORT:** Inside a 390x844 Android Material 3 viewport (accompanied outside the phone frame by a compact prototype traceability bar showing `PROTO-001`, `2026-12-15`, `v1` and controls for role, UI state, font scale 100%/130%, theme, login, and reminder simulation), the screen opens with a clean Top App Bar (title, month selector, backup state), one unmistakable primary action button (`+ Anotar horas extras`), a concise monthly total row with boss-report action, the chronological list of `DD/MM/YYYY LOTE ...` entries with clear Edit/Delete actions, and a Material 3 bottom navigation bar (`Horas`, `Días`, `Alertas`, plus `Gestión` for Superadmin).
- **FORM:** Code-led Operate mobile prototype, position 1, `seed: none (pinned)` ("material design 3", "botones grandes", "verde agricola", "dos secciones diferentes: pagina de horas y pagina de dias").
- **FINISH:** unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
