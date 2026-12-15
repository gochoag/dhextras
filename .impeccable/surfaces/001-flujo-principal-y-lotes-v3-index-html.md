---
version: 1
slug: "001-flujo-principal-y-lotes-v3-index-html"
primary_target: "design/2026-12-15_PROTO-001_flujo-principal-y-lotes/v3/index.html"
related_targets: []
---

# Surface Brief: PROTO-001 v3 Zero-Shift Editor, Full Name Worker Model, Calm Status & No Future Month (DH Extras)

- **Mode:** Operate (native Android Material Design 3 prototype evaluated locally in `design/`)
- **Target:** `design/2026-12-15_PROTO-001_flujo-principal-y-lotes/v3/index.html`
- **Design Read:** Reading this as: Mobile Android Operate utility prototype for agricultural field workers over 50 and a distinct deep-slate Superadmin console, daylight-only (`Claro solar`), permanent 130% legibility, dial ENERGY 1 / RHYTHM 2 / MOTION 1.
- **Unresolved product decisions:** Final boss-report message layout and final app logo/icon (plain text mark "DH Extras" used as honest placeholder).

## Direction contract

- **THESIS:** Refine `PROTO-001` into an ultra-stable, zero-mis-tap daylight Android experience: calm top-right status badges only (`✓ Respaldado`, `! Sin internet`, `X Sin conexión`) with no alarming offline banner; no `Sig.` button on the current month for either worker or superadmin (removing the dead future-month screen entirely); worker accounts carrying `Nombre y Apellido`, `Usuario`, and `Clave`; and a fixed-geometry guided lot editor where typing digits never shifts the keypad (`0px` shift) and editing an already-logged date keeps the entire numpad, `+ Agregar lote`, and `Guardar` completely visible without scrolling.
- **OWN-WORLD:** Daylight-only high-contrast Material Design 3 (`Claro solar`) natively scaled at 130% typography with `Atkinson Hyperlegible Next` (`400`/`500`/`700`, `tabular-nums`, slashed zeros): Hours in agricultural green (`#14532D` / `#CBE8D2` on `#F6F8F4`), Days in harvest earth ochre (`#7C3F00` / `#FDE2C4` on `#FAF7F2`), and Superadmin in deep slate (`#1B2A38` header / `#1F3A52` primary / `#DCE6F0` containers on `#F3F6F9`), reinforced by 1.5px-2px borders, `>= 48px` touch targets, and authored 2px-2.8px SVG icons on every action and status badge.
- **STORY:** On the current month, workers and superadmins see `< Ant.` and the centered month with no `Sig.` button; moving to a past month reveals `Sig.` to return forward, while keeping past months read-only for workers. Inside the editor, tapping a letter opens a rock-steady keypad whose vertical position never moves while typing digits or triggering validation, and an existing date uses an inline `Editando` tag inside the `Hoy` row plus a single-row horizontal chip strip so `+ Agregar lote` never slips below the fold. Superadmins create workers with `Nombre y Apellido`, `Usuario`, and `Clave`, and see human names across every filter, record card, and directory item.
- **FIRST VIEWPORT:** Inside a 390x844 Android Material 3 canvas (with compact external traceability panel showing `PROTO-001`, `2026-12-15`, `v3`), workers see the Top App Bar with calm status pill, centered month bar with hidden `Sig.`, single focal `+ Anotar` button, literal entries, `Enviar al jefe` below the list, and 3-tab bottom nav (`Horas`, `Días`, `Alertas`); Superadmins see the deep-slate `Administrador` header, organized filters with `Nombre y Apellido`, `+ Agregar registro`, owner-badged cards, and 3-tab admin bottom nav (`Registros`, `Trabajadores`, `Cuenta`).
- **FORM:** Code-led Operate mobile prototype, position 1, `seed: none (pinned)` ("quita este mensaje Sin internet... cambia el visto por ! y Error por X", "que el boton de Sig. no salga", "Nombre y Apellido, usuario, clave", "cuando agrego un numero se mueve la interfaz", "oculta el boton de agregar lote").
- **FINISH:** unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md (updated upon user approval), and every shipping raster carrying its provenance.
