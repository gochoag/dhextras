# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Native Android APK (Kotlin + Jetpack Compose + Material Design 3 + Room offline-first) backed by a Bun + TypeScript REST API and shared PostgreSQL 17 on the Tecnomovil VPS. Visual prototypes live locally in `design/` (HTML/CSS/JS served with Bun) for approval before Android implementation.

## Users

- **Primary users (field workers, 50+ years old):** Agricultural workers with minimal digital experience (they can open Facebook or TikTok at a basic level, but cannot compose or send a Gmail email). They log overtime hours and extra work days on their Android phones, often outdoors in daylight or at dusk, and need zero-friction touch controls, huge typography, and unmistakable Spanish wording.
- **Secondary user (superadmin / owner):** Creates worker accounts (`full_name` / Nombre y Apellido + `username` + `password`), resets forgotten passwords, and fixes erroneous worker entries inside the same Android APK. Initial superadmin account is provisioned via VPS CLI.

## Product Purpose

Provide a dead-simple, offline-first Android app for workers to record overtime hours ("Horas extras") and extra work days ("Días extras") in two strictly separate sections using the literal format `DD/MM/YYYY LOTE A10 y B20 y C2`, backed up automatically to PostgreSQL so a lost or stolen phone never erases a worker's records.

## Positioning

Unlike generic time-trackers that force numeric hour durations, email logins, and small text forms, DH Extras matches the worker's exact field notation (date plus one or more `[A-Z][1-99]` lot codes without `Ñ` or leading zeros, joined by `y`), separates Horas and Días cleanly, and replaces free-text typing with a direct guided lot builder (`A–Z` without `Ñ` + numeric keypad `1–99`).

## Operating Context

- Workers log entries at the end of a workday, sometimes without mobile data signal in agricultural lots, and later send their list to their supervisor (format to be finalized during prototype review, likely WhatsApp-ready plain text).
- Smart daily local reminders prompt the worker only when nothing has been logged that day.
- One entry per user per date per section (`hours` vs `days`) prevents accidental duplicate dates; editing an existing date adds or removes lots directly.

## Capabilities and Constraints

- **Two separate sections:** `Horas` (Horas extras) and `Días` (Días extras). No hour counts, no half-day vs full-day toggle.
- **Month navigation rules:**
  - **Current month:** Workers can add, edit, delete entries (up to today) and send reports to their boss. Neither workers nor superadmins see a `Sig.` (next month) button on the current month, preventing navigation into future months altogether.
  - **Past months:** Read-only archive for workers (can review entries, send reports to their boss, and use `Sig.` to return toward the current month; cannot add/edit/delete). Only the superadmin can add or correct forgotten entries in past months.
- **Lot code format:** Single uppercase letter `A` to `Z` (excluding `Ñ`) plus natural number `1` to `99` without leading zeros (`^[A-Z][1-9][0-9]?$`, e.g. `A4`, `A5`, `A10`, `B20`). One or more lots per entry, formatted as `DD/MM/YYYY LOTE A10 y B20 y C2`.
- **Auth & roles:** Username + password login (no email, no self-signup), with each worker storing `full_name` (`Nombre y Apellido`), `username`, and `password` hash. Strict `user_id` isolation for workers; superadmin has a visually distinct management interface inside the same APK (separate navigation, multi-filter ledger by worker/month/section/lot, explicit worker ownership banner on every record and editor, worker creation with `Nombre y Apellido` + `Usuario` + `Clave`, password reset, and past-month corrections).
- **Offline & status feedback:** Calm top-right status pill only (`✓ Respaldado`, `! Sin internet`, `X Sin conexión`) with no alarming full-width offline banner; entries save locally and back up automatically.
- **Theme & typography:** Daylight high-contrast light mode only (`Claro solar`), permanently set to the large senior-friendly scale (`130%`), with minimal, distraction-free copy.
- **Platform scope:** Android APK only; no production web app.
- **Language separation:** 100% English for internal code/DB/API/tests; 100% natural Spanish for all user-facing UI, with zero mixing.
- **Boss-report format (confirmed in PROTO-001 v4):** High-contrast ruled notebook-style PNG image shared directly to WhatsApp (single primary action `Enviar por WhatsApp`, no copy-text button). Centered uppercase worker name (`full_name`), centered section + month (`HORAS EXTRAS - DICIEMBRE 2026` / `DÍAS EXTRAS - DICIEMBRE 2026`), dynamic-height 2-column table (`FECHA` with `DD/MM/AAAA` subtitle | `LOTE` with `y`-joined codes), and footer row `Total: <N>`.
- **Undecided items:** Final app icon/logo (plain text name **DH Extras** used as placeholder until decided) and production API domain on Tecnomovil VPS (suggested port pair `[8141, 8142]` after `beront`).

## Brand Commitments

- Working display name: **DH Extras** (placeholder text mark; no final logo yet).
- Binding palette direction: **Agricultural green** ("verde agrícola") with Material Design 3 high contrast.

## Evidence on Hand

- Confirmed format example from owner: `14/12/2026 LOTE A10-B20-C02` and `D12-A02-B04`.
- Prototype entries displayed during design review must be explicitly labeled as editable demo data, never disguised as real user metrics.

## Product Principles

1. **Minimal text, zero visual noise:** Keep every screen calm and uncluttered; prefer one clean date button (`Hoy`) and a direct `Agrega el lote` letter-to-keypad flow without instructional walls or frequent-lot clutter.
2. **Never mix Horas and Días:** Keep both sections structurally and visually distinct so older users never log into the wrong ledger.
3. **Human Spanish over technical jargon:** Express offline state, month limits, errors, and confirmations in short, everyday Spanish.
4. **One record per date per section:** Prevent accidental duplicate dates by reopening the existing date for lot edits; restrict worker edits to the current month.
5. **High-contrast daylight readability and distinct admin shell:** Ship permanent large senior-friendly typography (`130%`) in daylight light mode only, and give the superadmin a clearly differentiated slate console with explicit worker ownership and filters.

## Accessibility & Inclusion

- Target WCAG AAA (`>= 7:1`) for primary text and buttons, strictly `>= 4.5:1` for secondary text and `>= 3:1` for control boundaries.
- Support Android system font scaling (tested up to `130%+` / `200%` without clipping or horizontal overflow).
- Every icon action carries an explicit Spanish text label; never rely on color alone for status or errors.
