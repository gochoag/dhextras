---
name: DH Extras
description: Daylight-only Material Design 3 design system at permanent 130% senior legibility for agricultural field workers and a deep-slate Superadmin console.
colors:
  primary: "#14532D"
  primary-hover: "#0F4022"
  on-primary: "#FFFFFF"
  primary-container: "#CBE8D2"
  on-primary-container: "#0A2E18"
  snackbar-action: "#6EE798"
  secondary: "#7C3F00"
  secondary-hover: "#5E2F00"
  on-secondary: "#FFFFFF"
  secondary-container: "#FDE2C4"
  on-secondary-container: "#3B1D00"
  admin-header: "#1B2A38"
  admin-on-header: "#FFFFFF"
  admin-primary: "#1F3A52"
  admin-primary-hover: "#142738"
  admin-container: "#DCE6F0"
  admin-on-container: "#0F1B26"
  error: "#9B1C1C"
  error-hover: "#7F1515"
  on-error: "#FFFFFF"
  error-container: "#FEE2E2"
  on-error-container: "#5C0B0B"
  warning-bg: "#FEF3C7"
  warning-ink: "#5C3200"
  warning-border: "#925600"
  surface: "#F6F8F4"
  surface-container: "#FFFFFF"
  surface-container-low: "#EBF1E7"
  surface-container-high: "#DDE7D6"
  on-surface: "#111C12"
  on-surface-variant: "#344736"
  outline: "#526654"
  outline-subtle: "#B6C5B4"
  scrim: "rgba(17, 28, 18, 0.56)"
  days-surface: "#FAF7F2"
  days-surface-container-low: "#F3EBE1"
  days-surface-container-high: "#EAE0D2"
  days-on-surface: "#1C150E"
  days-on-surface-variant: "#4A3A2B"
  days-outline: "#6E5844"
  days-outline-subtle: "#D1C0AE"
  admin-surface: "#F3F6F9"
  admin-surface-low: "#E6EDF4"
  admin-ink: "#121B24"
  admin-ink-variant: "#334556"
  admin-outline: "#4E6275"
  admin-outline-subtle: "#B8C7D6"
typography:
  display:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "34px"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "0em"
  headline:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "26px"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "0em"
  title:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "22px"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "0em"
  ledger-code:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "22px"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "0em"
    fontFeature: '"tnum" 1'
  input:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "20px"
    fontWeight: 500
    lineHeight: 1.35
    letterSpacing: "0em"
  body:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "18px"
    fontWeight: 400
    lineHeight: 1.4
    letterSpacing: "0em"
  label:
    fontFamily: '"Atkinson Hyperlegible Next", system-ui, -apple-system, "Segoe UI", sans-serif'
    fontSize: "16px"
    fontWeight: 700
    lineHeight: 1.3
    letterSpacing: "0em"
rounded:
  tag: "8px"
  control: "12px"
  card: "16px"
  sheet: "24px"
  pill: "999px"
spacing:
  xs: "4px"
  sm: "6px"
  md: "8px"
  lg: "10px"
  xl: "12px"
  2xl: "14px"
  3xl: "16px"
  bottom-clearance: "92px"
components:
  button-primary-xl:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.card}"
    padding: "14px 16px"
    height: "64px"
  button-primary-xl-hover:
    backgroundColor: "{colors.primary-hover}"
    textColor: "{colors.on-primary}"
  button-primary-days-xl:
    backgroundColor: "{colors.secondary}"
    textColor: "{colors.on-secondary}"
    rounded: "{rounded.card}"
    padding: "14px 16px"
    height: "64px"
  button-admin-lg:
    backgroundColor: "{colors.admin-primary}"
    textColor: "{colors.admin-on-header}"
    rounded: "{rounded.card}"
    padding: "12px 16px"
    height: "60px"
  button-admin-lg-hover:
    backgroundColor: "{colors.admin-primary-hover}"
    textColor: "{colors.admin-on-header}"
  button-tonal-lg:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    rounded: "{rounded.card}"
    padding: "12px 16px"
    height: "60px"
  button-outlined-md:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.control}"
    padding: "10px 14px"
    height: "54px"
  button-danger-md:
    backgroundColor: "{colors.error}"
    textColor: "{colors.on-error}"
    rounded: "{rounded.control}"
    padding: "10px 14px"
    height: "54px"
  input-field:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    typography: "{typography.input}"
    rounded: "{rounded.control}"
    padding: "12px 14px"
    height: "58px"
  entry-card:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    rounded: "{rounded.card}"
    padding: "14px"
  status-pill-synced:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    typography: "{typography.label}"
    rounded: "{rounded.tag}"
    padding: "5px 10px"
  status-pill-offline:
    backgroundColor: "{colors.warning-bg}"
    textColor: "{colors.warning-ink}"
    typography: "{typography.label}"
    rounded: "{rounded.tag}"
    padding: "5px 10px"
  status-pill-error:
    backgroundColor: "{colors.error-container}"
    textColor: "{colors.on-error-container}"
    typography: "{typography.label}"
    rounded: "{rounded.tag}"
    padding: "5px 10px"
  live-preview-box:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    typography: "{typography.ledger-code}"
    rounded: "{rounded.control}"
    padding: "0 12px"
    height: "50px"
  lot-chip-selected:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.ledger-code}"
    rounded: "{rounded.control}"
    padding: "3px 4px 3px 12px"
    height: "48px"
  numpad-add-button:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    rounded: "{rounded.control}"
    padding: "6px 14px"
    height: "50px"
  bottom-nav-pill-hours:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    rounded: "{rounded.pill}"
    width: "60px"
    height: "34px"
  bottom-nav-pill-days:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    rounded: "{rounded.pill}"
    width: "60px"
    height: "34px"
  bottom-nav-pill-admin:
    backgroundColor: "{colors.admin-container}"
    textColor: "{colors.admin-on-container}"
    rounded: "{rounded.pill}"
    width: "60px"
    height: "34px"
  snackbar:
    backgroundColor: "{colors.on-surface}"
    textColor: "{colors.surface}"
    rounded: "{rounded.control}"
    padding: "10px 14px"
---

# Design System: DH Extras

## Overview

**Creative North Star: "The Sunlight Field Ledger"**

DH Extras is a daylight-only (`Claro solar`) native Android Material Design 3 utility designed for agricultural field workers over 50 and a separate Superadmin console inside the same APK. Every screen is permanently authored at 130% senior legibility with crisp ink-on-surface contrast, generous touch targets, minimal Spanish copy, and literal `DD/MM/YYYY LOTE A10-B20-C02` entries that stay immediately readable under direct sun without glasses or technical fluency.

Visual stability and role clarity drive every layout choice. Three distinct Material 3 worlds prevent cross-ledger or cross-role confusion: agricultural deep green for Hours (`Horas extras`), warm harvest earth ochre for Days (`Días extras`), and deep administrative slate for the Superadmin console (`Administrador`), where worker accounts consistently identify people by `Nombre y Apellido`, `Usuario`, and `Clave`. Inside the guided lot editor, fixed-geometry regions keep the numeric keypad rock-steady with `0px` vertical shift while typing digits, triggering validation, or editing an existing date. Confirmed visual rejections include dark mode, font-size toggles, alarming full-width offline banners, frequent-lot suggestion chips, dead future-month screens (`Sig.` is hidden on the current month), icon-only controls, uppercase eyebrow kickers, muted low-contrast gray ink, and ambient card shadows.

**Key Characteristics:**
- Daylight-only (`Claro solar`) high-contrast Material Design 3 across three distinct palettes: Agricultural Green (Hours), Harvest Earth Ochre (Days), and Deep Slate (Superadmin).
- Permanent 130% senior typography in Atkinson Hyperlegible Next (`400`/`500`/`700`) with `tabular-nums` and slashed zeros so lot codes like `D12-A02-B04` never blur together.
- Calm top-right status badges only (`✓ Respaldado`, `! Sin internet`, `X Sin conexión`) with authored SVG icons and zero alarming full-width offline banners.
- Zero-shift fixed-geometry guided lot editor (`A–Z` without `Ñ` -> `1–99` numpad without leading zeros, `0` disabled as first digit) where the `50px` pinned preview, inline `Editando` tag, single-row lot strip, numpad, `+ Agregar lote`, and `Guardar` stay visible without scrolling.
- Dynamic-height ruled notebook PNG report (`FECHA (DD/MM/AAAA) | LOTE`, `Total: N`) shared directly via a single `Enviar por WhatsApp` button.
- Strictly flat tonal surfaces reinforced by `1.5px–2px` borders, `>= 48px` touch targets (`54px–64px` on primary and list actions), and fast `120ms–200ms` Operate motion.

## Colors

The palette is strictly daylight high-contrast (`Claro solar`, no dark mode), pairing three unmistakable worlds—Agricultural Green for Hours, Harvest Earth Ochre for Days, and Deep Slate for the Superadmin console—supported by Field Crimson error and Amber Signal warning semantics.

### Primary
- **Agricultural Deep Green** (`#14532D`): Primary interactive accent for Hours (`Horas extras`), Login, and Alerts; darkens on fine-pointer hover (`#0F4022`) and pairs with Pure Daylight White ink (`#FFFFFF`).
- **Leaf Tint Container** (`#CBE8D2`): Tonal fill for the active Hours and Alerts bottom-nav pill, `✓ Respaldado` status badges, Hours section tags, tonal secondary buttons (`Enviar al jefe`, `+ Agregar lote`), and the pinned Hours live preview box; paired with Forest Night Ink (`#0A2E18`, also the Hours keyboard focus ring).
- **Undo Mint Action** (`#6EE798`): High-contrast action ink reserved strictly for the `Deshacer` button inside the dark-inverted Material 3 confirmation snackbar (`#111C12`).

### Secondary
- **Harvest Earth Ochre** (`#7C3F00`): Exclusive primary accent for the Days (`Días extras`) ledger, editor, and Days filter chips; darkens on fine-pointer hover (`#5E2F00`) and pairs with Pure Daylight White ink (`#FFFFFF`).
- **Warm Apricot Container** (`#FDE2C4`): Tonal fill for the active Days bottom-nav pill, Days section tags, tonal Days buttons, and the pinned Days live preview box; paired with Dark Bark Ink (`#3B1D00`, also the Days focus ring).

### Tertiary
- **Superadmin Deep Slate** (`#1B2A38` header / `#1F3A52` primary): Exclusive console chrome for the Superadmin status bar, top app bar, editor ownership banner, and primary admin actions (`Crear trabajador`, `Agregar registro`, `Guardar`); darkens on hover (`#142738`) and pairs with crisp white ink (`#FFFFFF`). Focus ring uses `#1F3A52`.
- **Slate Tint Container** (`#DCE6F0`): Tonal fill for active Superadmin bottom-nav pills, pinned `Viendo a: <Nombre y Apellido>` ownership strips, owner badges on record cards, and admin loading skeletons; paired with Deep Slate Ink (`#0F1B26`).
- **Field Crimson** (`#9B1C1C`): Destructive confirmations (`Sí, borrar`), outlined delete/logout actions (`Borrar`, `Cerrar sesión`), and error borders; darkens on hover (`#7F1515`) with white ink (`#FFFFFF`).
- **Rose Alert Container** (`#FEE2E2`): Error alert boxes, `X Sin conexión` top-right status pills, and connection-error states, paired with Burgundy Error Ink (`#5C0B0B`).
- **Amber Signal Warning** (`#FEF3C7` fill, `#5C3200` ink, `#925600` border): Calm `! Sin internet` top-right status badges, `En teléfono` pending-sync tags on offline-saved entries, and the inline `Editando` tag inside the editor's date button.

### Neutral
- **Hours Daylight Neutrals**: Field-tinted off-white ground (`#F6F8F4`, also snackbar ink), pure white elevated cards and inputs (`#FFFFFF`), soft sage recessed band (`#EBF1E7`), muted sage skeleton fill (`#DDE7D6`), Forest Charcoal primary ink (`#111C12`, also snackbar ground), Moss Slate secondary ink (`#344736`), Field Border interactive outline (`#526654`), Subtle Sage structural divider (`#B6C5B4`), and translucent modal scrim (`rgba(17, 28, 18, 0.56)`).
- **Days Warm Earth Neutrals**: Warm Parchment ground (`#FAF7F2`), pure white cards (`#FFFFFF`), Sand Low recessed surface (`#F3EBE1`), Clay High skeleton surface (`#EAE0D2`), Umber Charcoal primary ink (`#1C150E`), Warm Bark secondary ink (`#4A3A2B`), Soil Border interactive outline (`#6E5844`), and Warm Sand structural divider (`#D1C0AE`).
- **Superadmin Slate Neutrals**: Cool Slate Mist ground (`#F3F6F9`), pure white filter panels and cards (`#FFFFFF`), Ice Slate recessed surface (`#E6EDF4`), Charcoal Slate primary ink (`#121B24`), Steel Slate secondary ink (`#334556`), Slate Border interactive outline (`#4E6275`), and Cool Slate structural divider (`#B8C7D6`).

### Named Rules
**The Three-World Chromatic Separation Rule.** Hours (`Horas extras`) live in agricultural deep green (`#14532D` on `#F6F8F4`), Days (`Días extras`) shift both accent and neutral ground to harvest earth ochre (`#7C3F00` on `#FAF7F2`), and the Superadmin console inhabits deep administrative slate (`#1B2A38` header, `#1F3A52` primary on `#F3F6F9`). Semantic status pills and ledger-type badges retain their green, ochre, amber, and crimson coding across worlds so meaning stays consistent without bleeding console chrome.

**The Daylight AAA & Calm Status Rule.** DH Extras ships strictly in daylight `Claro solar` with WCAG AAA primary contrast (`>= 7:1`), never offering dark mode or low-contrast gray ink. Connectivity and backup state appear exclusively in the top-right status badge (`✓ Respaldado`, `! Sin internet`, `X Sin conexión`) combining color, authored SVG geometry, and plain Spanish—never as an alarming full-width offline banner.

## Typography

**Display Font:** Atkinson Hyperlegible Next (fallback: `system-ui, -apple-system, "Segoe UI", sans-serif`)
**Body Font:** Atkinson Hyperlegible Next (fallback: `system-ui, -apple-system, "Segoe UI", sans-serif`)
**Label/Mono Font:** Atkinson Hyperlegible Next with `tabular-nums` (`font-feature-settings: "tnum" 1`)

**Character:** A single low-vision-engineered humanist sans-serif family loaded in Regular (`400`), Medium (`500`), and Bold (`700`) weights and permanently sized at 130% senior scale. Exaggerated glyph distinctions—slashed zeros, hooked uppercase `I`, and open apertures—make dates (`14/12/2026`) and lot codes (`A10-B20-C02`) effortless to verify outdoors without resorting to a cramped monospace typeface.

### Hierarchy
- **Display** (`700`, `34px`, `1.3` line-height): Login screen brand title (`DH Extras`) only.
- **Headline** (`700`, `26px` worker / `24px` Superadmin, `1.3` line-height): Top App Bar titles (`Horas extras`, `Días extras`, `Alertas`, `Administrador`, `Trabajadores`, `Cuenta`).
- **Title** (`700`, `20px–23px`, `1.3` line-height): Modal dialog titles, numpad keys, and lot character slots (`23px`); sheet titles, section headings, empty/error headings, XL CTA labels, and letter keys (`22px`); worker directory full names and heads-up notification titles (`21px`); step headings, toggle titles, summary counts, field labels, and LG CTA labels (`20px`).
- **Ledger Code** (`700`, `19px–22px`, `1.3` line-height, `tabular-nums`): Literal work-entry strings on ledger cards (`22px`, wrapping cleanly between `DD/MM/YYYY` and `LOTE ...` with `white-space: nowrap` per token), pinned single-line live preview (`20px`), selected lot chips (`20px`), and boss-report preview lines (`19px`, `1.5` line-height).
- **Input** (`500`, `20px` standard / `18px` compact admin filters, `1.35` line-height): Outlined text, search, password, date, and select fields; never drops below `18px`.
- **Body** (`400`–`500`, `18px–20px`, `1.35–1.4` line-height): Login subtitle (`20px`), dialog bodies, empty/error explanations, and account summary lines (`19px`); notification body, helper notes, reminder descriptions, and past-month notices (`18px`).
- **Label** (`700`, `14px–19px`, `1.3` line-height, sentence case): Medium buttons, choice toggles, month titles, and `+ Agregar lote` (`19px`); card actions, `Volver`, snackbar copy/Undo, and single-date row (`18px`); month nav buttons, admin filter chips, owner badges, and `Letra` reset (`17px`); bottom-nav labels, worker sync pills, and section badges (`16px`); admin sync pills, filter labels, `Quitar` chip controls, and `En teléfono` tags (`15px`); inline `Editando` date tag (`14px`). Zero uppercase eyebrow kickers.

### Named Rules
**The Permanent 130% Senior Scale Rule.** Typography is natively authored at senior-first scale (`18px` body, `20px` inputs, `22px` literal ledger codes, `26px` screen headlines, `34px` login mark) with no in-app font-size switcher, while preserving clean reflow under Android OS accessibility scaling.

**The Tabular Ledger Rule.** Dates, month headers, result counts, numpad keys, character slots, live preview strings, boss reports, and literal `DD/MM/YYYY LOTE ...` entries set `tabular-nums` in Atkinson Hyperlegible Next so figures align cleanly and `0`/`O`, `1`/`I`, and `B`/`8` stay unmistakable under glare.

## Layout

DH Extras uses a strict single-column portrait flow tuned to a `390x844` Android Material Design 3 viewport with zero horizontal overflow on screens. Every authenticated view follows a three-band shell: a non-scrolling Top App Bar, an independently scrolling content region (`14px` horizontal padding, `14px` vertical stack gap, and `92px` bottom clearance so the floating Undo snackbar never overlaps the final card's actions), and a persistent 3-tab Bottom Navigation Bar anchored above the Android gesture bar.

- **Worker Ledger Screens (`Horas` / `Días`):** The Top App Bar holds the screen title, calm top-right status pill, and a 3-column (`auto minmax(0, 1fr) auto`) month bar (`< Ant.`, centered month label, `Sig. >`). On the current month, `Sig.` is hidden in place (`visibility: hidden`, disabled, non-focusable) so the month stays optically centered and future months cannot be opened; moving to a past month reveals `Sig.` and swaps the focal CTA for a read-only archive notice. In the current month, a single `64px` primary button sits at the top, followed by chronological entry cards (`12px` vertical gap), with the `Enviar al jefe` summary box anchored at the bottom of the list (`ledger-bottom-report`).
- **Superadmin Console (`Registros` / `Trabajadores` / `Cuenta`):** Deep-slate top bar with an optional pinned `Viendo a: <Nombre y Apellido>` ownership strip whenever filtered to one worker. Above the filtered ledger sits a compact `10px`-padded multi-filter card (`Trabajador` dropdown showing `Nombre y Apellido (usuario)`, `Buscar lote` search input, month bar with hidden `Sig.` on current month, and a 3-column `Todos` / `Horas` / `Días` chip row), followed by live result count, `Agregar registro`, and owner-badged cards.
- **Zero-Shift Guided Entry Editor:** Opens full-height with fixed header (`Volver` + section title), optional deep-slate admin ownership/type banner, fixed-height `50px` pinned live preview dock, compact `8px`-spaced scrollable body, and fixed `64px` `Guardar` footer. Inside the body, the `48px` single-line `Hoy` date row carries an inline `Editando` badge when reopening a saved date, selected lots stay in a single horizontal scrollable row (`flex-wrap: nowrap`), the 5-column `A–Z` letter grid collapses into the `3x4` numeric keypad + `50px` `+ Agregar lote` button upon choosing a letter, and validation messages sit strictly below the keypad.
- **Spacing & Touch Targets:** Tight gaps `4px` (`xs`) and `6px` (`sm`), editor and grid rhythm `8px` (`md`), card internal spacing `10px` (`lg`), list gaps `12px` (`xl`), viewport gutters and card padding `14px` (`2xl`), login/dialog gutters `16px` (`3xl`), and `92px` bottom clearance. Every in-app touch target obeys a strict `48px` floor (`48px` month arrows, `Volver`, `Quitar`, `Letra`, `Hoy`, chips, admin inputs, numpad keys, snackbar Undo, switch; `50px` `+ Agregar lote`; `52px` letter keys, `Ver clave`, notification actions; `54px` MD buttons and entry Edit/Delete; `56px` choice toggles; `58px` standard inputs; `60px` LG buttons and bottom-nav items; `64px` focal XL CTAs).
- **Responsive Breakpoints:** Desktop review host (`> 860px`) frames the `390x844` phone beside the external traceability bar; tablet (`<= 860px`) collapses the review panel above a max-`430px` phone frame; direct mobile (`<= 480px`) transitions the phone stage to a full-bleed `100dvh` flex shell with zero outer border or radius.

### Named Rules
**The Zero-Shift Fixed-Geometry Editor Rule.** Inside the guided lot editor, typing digits, triggering validation feedback, or editing an already-logged date must cause `0px` vertical shift of the numeric keypad. The `50px` single-line live preview stays pinned, existing dates use an inline `Editando` badge inside the `Hoy` row, added lots stay on a single horizontal strip, and validation alerts render below the keypad so the numpad, `+ Agregar lote`, and `Guardar` remain visible simultaneously without scrolling.

## Elevation & Depth

DH Extras is strictly flat at rest, using stepped daylight tonal fills (`surface` -> `surface-container-low` -> `surface-container` white cards -> `surface-container-high` skeletons) reinforced by crisp `1.5px` structural dividers (`outline-subtle`) and `2px` interactive or semantic borders (`outline`, active section accent, `error`, `warning-border`). Pressed choice toggles reinforce selection via an inner `1px` inset ring rather than a drop shadow.

Drop shadows are reserved exclusively for floating system-level overlays that detach from the scroll plane, while full-screen sheets and centered dialogs separate from underlying content using a `rgba(17, 28, 18, 0.56)` modal scrim.

### Shadow Vocabulary
- **Snackbar Lift** (`box-shadow: 0 10px 24px rgba(0, 0, 0, 0.25)`): Floating dark-inverted confirmation and Undo snackbar hovering `78px` above the bottom edge.
- **Notification Lift** (`box-shadow: 0 14px 32px rgba(17, 28, 18, 0.28)`): Heads-up daily reminder banner floating over the Top App Bar with a `2px` primary border.
- **Choice Inner Ring** (`box-shadow: inset 0 0 0 1px var(--section-accent)`): Crisp inner border reinforcement on active reminder-hour and date choice toggles without casting an external shadow.

### Named Rules
**The Crisp Border Over Shadow Rule.** In-app cards, buttons, inputs, filter panels, sheets, dialogs, and navigation bars carry zero drop shadows. Depth is conveyed through stepped daylight tonal fills and `1.5px–2px` borders; drop shadows belong strictly to floating system overlays (Undo snackbar and heads-up reminder notification).

## Shapes

A five-tier corner hierarchy clarifies containment level from compact tags up to rising modal sheets, paired with full pills for Material Design 3 indicators:

- **Tags & character slots (`8px` radius):** Calm top-right status pills (`Respaldado`, `Sin internet`, `Sin conexión`), owner and section badges, `En teléfono` tags, inline `Editando` and `Cambiar` pills, lot-builder character slots (`42x44px`), chip `Quitar` buttons, admin editor select, and snackbar `Deshacer` hits.
- **Controls & interactive panels (`12px` radius):** Text inputs, select fields, medium buttons (`54px`), entry Edit/Delete buttons, choice toggles, month nav buttons, `Volver` button, single-date row and drawer, pinned `50px` live preview box, selected lot chips, `A–Z` letter keys, numpad keys, `+ Agregar lote` button, past-month notices, report preview box, and Undo snackbar.
- **Cards, focal CTAs & dialogs (`16px` radius):** Entry cards, worker directory cards, bottom boss-report card, admin filter panel, XL (`64px`) and LG (`60px`) buttons, settings toggle rows, account summaries, empty/error boxes, centered modal dialogs, and heads-up reminder notifications.
- **Rising compact sheets (`24px` top-left and top-right radius):** Boss Report sheet anchored flush to the bottom edge with a `2px` top `outline` border.
- **Material 3 pills (`999px` radius):** Bottom navigation active destination pills (`60x34px`), reminder switch track (`60x36px`) and thumb (`26x26px`), and Android gesture bar. (The external desktop prototype simulator wraps the viewport in a `32px` frame that collapses to `0px` at `<= 480px`.)

Borders stay consistent across all three worlds: `1.5px` for passive dividers and compact status badges, and `2px` for every interactive control, card, filter box, modal dialog, and semantic alert.

## Components

Components feel sturdy, calm, and unmistakable for older hands—crisp `2px` borders, authored `2px–2.8px` SVG icons paired with explicit Spanish labels on every action, fast tactile press feedback (`scale(0.95)`–`scale(0.98)` over `120ms–140ms` with `cubic-bezier(0.23, 1, 0.32, 1)`), fine-pointer-only hover rules (`@media (hover: hover) and (pointer: fine)`), high-contrast `3px` `focus-visible` outlines (`2px` offset), and full collapse to `0.01ms` under `prefers-reduced-motion: reduce`.

### Buttons
Full-width or two-up Material 3 buttons with explicit icon-plus-Spanish-label pairing and zero icon-only variants.
- **Shape & Sizes:** Card radius (`16px`) on focal XL (`64px` height, `22px` bold, `14px 16px` padding) and LG (`60px` height, `20px` bold, `12px 16px` padding) buttons; control radius (`12px`) on MD (`54px` height, `19px` bold, `10px 14px` padding) secondary and dialog buttons.
- **Primary / Admin:** Solid active section accent (`#14532D` Hours, `#7C3F00` Days) or Deep Slate (`#1F3A52` Superadmin) with white ink, `10px` icon gap, and darkened hover state (`#0F4022`, `#5E2F00`, `#142738`).
- **Tonal / Outlined / Danger:** Tonal (`Enviar al jefe`) fills with active section container plus `2px` section-accent border; Outlined uses crisp white surface (`#FFFFFF`) with `2px` `outline`; Danger filled (`Sí, borrar`) uses `#9B1C1C` with white ink; Danger Outlined (`Cerrar sesión`, entry `Borrar`) pairs `#FFFFFF` surface with `2px` `#9B1C1C` border and crimson ink.
- **States:** `scale(0.97)` press over `140ms` ease-out; `opacity: 0.55` and `not-allowed` cursor when disabled.

### Chips & Badges
Compact, high-contrast status indicators and touch filters that always pair geometry with plain Spanish.
- **Calm Top-Right Status Badges:** `8px`-radius pills (`5px 10px` padding, `1.5px` border, `16px` worker / `15px` admin bold) carrying an authored `20px` SVG icon plus short status text: `✓ Respaldado` (`#CBE8D2` / `#0A2E18`), `! Sin internet` (`#FEF3C7` / `#5C3200` / `#925600` border), and `X Sin conexión` (`#FEE2E2` / `#5C0B0B` / `#9B1C1C` border).
- **Selected Lot Chips:** Single-row `48px`-tall solid section-accent chips (`12px` radius, `3px 4px 3px 12px` padding, `20px` bold `tabular-nums` lot code) enclosing an explicit `48x48px` outlined `Quitar` button (`8px` radius, `1.5px` white border, close SVG + `15px` bold label).
- **Superadmin Filter Chips & Ownership Badges:** Equal 3-column `48px` filter chips (`Todos`, `Horas`, `Días`; `12px` radius, `2px` border) reveal a checkmark SVG and fill with slate (`#1F3A52`), green (`#14532D`), or ochre (`#7C3F00`) when pressed. Record cards carry `8px`-radius slate `Owner` badges (`Nombre y Apellido` + user SVG) alongside green `Horas` or ochre `Días` section badges.

### Cards / Containers
Flat white (`#FFFFFF`) content blocks with `2px` `outline-subtle` borders and `16px` radius over tinted daylight grounds.
- **Chronological Entry Cards:** `14px` padding, `10px` internal vertical gap: weekday header (`18px` bold) + optional amber `En teléfono` tag, large `22px` bold `tabular-nums` literal string (`14/12/2026 LOTE A10-B20-C02`), and a two-column row of `54px` `Editar` / `Borrar` buttons (omitted on read-only worker past months; labeled `Corregir` / `Borrar` in Superadmin).
- **Worker Directory Cards (Superadmin):** Display `21px` bold `Nombre y Apellido`, `16px` `Usuario: <username>`, green/ochre count badges (`Horas: N fechas`, `Días: N fechas`), and stacked full-width `54px` actions (`Ver sus registros`, `Cambiar clave`).
- **Bottom Boss-Report Box & Dialogs:** `Enviar al jefe` lives in a `16px`-radius `surface-container-low` card at the bottom of the ledger (`14px` padding). Centered dialogs (`max-width: 354px`, `20px 16px` padding, `180ms` entrance) stack full-width `54px` action buttons vertically (`10px` gap) to eliminate cramped side-by-side labels.

### Inputs / Fields
Outlined Material 3 fields with explicit stacked Spanish `<label>` elements and generous touch geometry.
- **Standard Fields:** `58px` minimum height, `12px` radius, `12px 14px` padding, `2px` solid `outline` border on `#FFFFFF` fill, `20px` Medium (`500`) text, paired with `20px` bold labels (`8px` gap). Login password provides a standalone `52px` `Ver clave` / `Ocultar clave` toggle button with eye SVG.
- **Compact Admin Filter Fields:** `48px` minimum height, `8px 10px` padding, `18px` text, paired with `15px` bold `admin-ink-variant` labels (`3px` gap) so entries remain visible above the fold.
- **Focus & Validation:** `3px` solid active focus-ring outline (`2px` offset) and accent-colored caret; validation errors render inside a `12px`-radius Rose Alert Container (`2px` `#9B1C1C` border, `18px` bold `#5C0B0B` text).

### Navigation
Role-specific Top App Bars and 3-tab Bottom Navigation Bars that keep Worker and Superadmin spaces visually unmistakable.
- **Worker Top App Bar:** White (`#FFFFFF`) header with `1.5px` bottom divider, `26px` section-accented title, calm top-right status pill, and single-line `48px`-button month bar with hidden `Sig.` on the current month.
- **Superadmin Top App Bar:** Deep Slate (`#1B2A38`) status bar and header (`#FFFFFF` ink, shield SVG + `24px` title, top-right status pill) plus a conditional pinned `Viendo a: <Nombre y Apellido>` slate-tint strip (`#DCE6F0`) with a `48px` `Ver todos` clear button.
- **Bottom Navigation Bar:** Fixed `#FFFFFF` footer with `2px` top `outline-subtle` border and `60px`-tall items carrying a `60x34px` `999px`-radius active pill (green for Hours/Alerts, warm apricot for Days, slate tint for Superadmin), `24px` SVG icons (`2` -> `2.6` stroke when active), and `16px` bold Spanish labels (`Horas` / `Días` / `Alertas` for workers; `Registros` / `Trabajadores` / `Cuenta` for Superadmin).

### Zero-Shift Guided Lot Editor & Pinned Preview
DH Extras's signature full-height editor sheet (`200ms` slide-up with `cubic-bezier(0.32, 0.72, 0, 1)`), scoped cleanly to Hours green or Days ochre even when opened from the slate Superadmin console.
- **Pinned Live Preview Dock:** Fixed `50px`-tall tonal box (`section-container` fill, `2px` `section-accent` border, `12px` radius, `0 12px` padding, horizontal scroll) rendering the single-line `20px` bold `tabular-nums` output (`15/12/2026 LOTE A10-B20-C02`) without changing height as lots grow.
- **Single `Hoy` Date Row & Collapsible Drawer:** `48px` full-width button showing calendar SVG + `Hoy` (or `Ayer` / `DD/MM/YYYY`), an inline `14px` amber `Editando` tag when reopening an existing entry, and a tonal `Cambiar` / `Cerrar` pill that toggles a `2px` section-accented drawer (`Hoy`, `Ayer`, `Otro día`).
- **Fixed-Geometry Letter-to-Keypad Builder:** Step 1 renders a 5-column grid of 26 `52px` letter keys (`A–Z`, excluding `Ñ`). Selecting a letter reveals Step 2: three `42x44px` character slots (`[A][5][_]` where the 2nd digit is optional once 1–9 is typed) + `48px` `Letra` button, a compact `3x4` keypad of `48px` keys (`1–9`, 2-column muted `Borrar` with backspace SVG, and `0` disabled when no first digit is entered), a full-width `50px` tonal `+ Agregar lote <CODE>` action bar directly below the keypad, and a below-keypad validation box so typing digits never shifts any button. Tapping `Guardar` (`64px` XL footer) auto-commits a valid ready draft lot (`A5` or `A15`).

### Material 3 Switch & Undo Snackbar
- **Reminder Switch:** `64x48px` touch hit area enclosing a `60x36px` pill track (`2px` border) and `26x26px` thumb (`180ms` ease-out) bearing an inline checkmark SVG when ON and dash SVG when OFF.
- **Undo Snackbar:** Floating `#111C12` banner (`12px` radius, `10px 14px` padding, `12px` inset, `78px` bottom offset) displaying `18px` bold plain-Spanish confirmation alongside a `48px` `#6EE798` `Deshacer` action for `5.2s`.

## Do's and Don'ts

### Do:
- **Do** shift both accent and neutral surfaces across the three Material 3 worlds: Hours green (`#14532D` on `#F6F8F4`), Days ochre (`#7C3F00` on `#FAF7F2`), and Superadmin deep slate (`#1B2A38` / `#1F3A52` on `#F3F6F9`).
- **Do** communicate connectivity strictly through the calm top-right status badge (`✓ Respaldado`, `! Sin internet`, `X Sin conexión`) using authored SVG icons and high-contrast semantic pills.
- **Do** hide `Sig.` in place (`visibility: hidden`, disabled, non-focusable) on the current month for both workers and superadmins, revealing it only when reviewing past months.
- **Do** preserve `0px` vertical keypad shift inside the guided lot editor via the fixed `50px` single-line live preview, inline `Editando` date tag, single-row horizontal lot strip, and below-keypad validation alerts.
- **Do** identify workers by `Nombre y Apellido` alongside `Usuario` and `Clave` across worker creation, admin filters, pinned ownership strips, record badges, directory cards, account summaries, and boss reports.
- **Do** maintain the permanent 130% senior typography scale in Atkinson Hyperlegible Next (`>= 18px` body/inputs, `tabular-nums` on all dates and lot codes), `>= 48px` touch targets, explicit Spanish labels on every SVG icon, and `Deshacer` snackbar recovery after mutations.

### Don't:
- **Don't** add dark mode, theme selectors, or in-app font-scale toggles—DH Extras is strictly daylight `Claro solar` at permanent 130% legibility.
- **Don't** display alarming full-width offline warning banners, dead future-month screens, or frequent-lot chip bars inside the editor.
- **Don't** replace the guided `A–Z` (without `Ñ`) + `01–99` keypad lot builder with free-text QWERTY typing, or let validation alerts or multi-row chip wrapping push `+ Agregar lote` or `Guardar` off-screen.
- **Don't** render icon-only buttons, bare `×` glyph icons, Unicode emojis, uppercase eyebrow kickers, low-contrast gray ink, or drop shadows on cards, buttons, inputs, dialogs, or navigation bars.
- **Don't** mix Hours and Days in one worker ledger, bleed agricultural green onto Superadmin console surfaces, or add hour-duration inputs or half-day toggles.
- **Don't** expose English copy, Spanglish, HTTP error codes, or technical jargon (`sync`, `token`, `login`, `null`) in any user-facing label, badge, dialog, or snackbar.
