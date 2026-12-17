# STATUS.md — Estado y Continuidad del Proyecto `dhextras`

Documento vivo (versionado en Git, **sin secretos ni credenciales**) para que cualquier nueva sesión retome exactamente donde quedó el proyecto.

---

## 1. Resumen de Hitos

| Fase | Rama | Estado | Verificación |
|---|---|---|---|
| Reglas, producto y prototipo `PROTO-001 v3` | `design/proto-001` | Mergeado en `main` | Aprobado por el usuario; `DESIGN.md` y `PRODUCT.md` actualizados |
| Base de datos PostgreSQL 17 + API Bun + Deploy VPS | `feat/backend-api` | Mergeado en `main` | `48 pass / 0 fail`; Jurado Neutral `APPROVED`; `vps-check`, `hadolint`, `Trivy` (0 críticas) y carga `oha` en verde |
| App nativa Android + `PROTO-001 v4` + CLI interactivo | `feat/android-app` | Mergeado en `main` | Backend `54 pass / 0 fail`; Android `54 pass / 0 fail`; Jurado Neutral `APPROVED`; `app-localRelease.apk` R8 (`p50 9 ms`) verificado en vivo |
| Alerta modal `SÍ / NO` con voz (`PROTO-002 v2`) y alarma exacta | `feat/reminder-sound-and-polish` | Mergeado en `main` | Android `58 pass / 0 fail` (13 suites); Jurado Neutral `APPROVED`; `AlarmClock` y modal verificados en vivo por ADB |
| Despliegue final en VPS Tecnomovil + Auto-actualización APK (`PROTO-003 v1`) | `chore/vps-deploy` | **Listo para alta en VPS, Secrets y primer merge a `main`** | Backend + VPS `vps-check` y Docker `/health` en verde (`https://dhextras.ochylabs.top`, `[8141, 8142]`); Android `68 pass / 0 fail` (15 suites); Jurado Neutral `APPROVED` (0 hallazgos); `app-release-unsigned.apk` R8 (`1.89 MB`) compilado; workflow `.github/workflows/apk.yml` + auto-actualizador in-app (`ON_RESUME`, SHA-256, `0 bytes` en VPS y limpieza automática en teléfono) listos |

---

## 2. Estado Actual (`feat/android-app`)

### Completado y pendiente de pruebas manuales + commit/PR
- **Reglas de lotes `PROTO-001 v4` y migración `002` (`bd/`, `backend/`, `android/`):**
  - Lotes naturales `1-99` sin cero inicial (`^[A-Z][1-9][0-9]?$`: `A1`, `A4`, `A10`, `Z99`; rechaza `0`, `00`, `01..09`, `Ñ`, duplicados y >30 lotes).
  - Separador visible `" y "` (`14/12/2026 LOTE A1 y B5 y C15`).
  - Migración compatible hacia atrás `bd/migrations/002_lot_code_no_leading_zero.sql` (normaliza lotes heredados `A02 -> A2`, deduplica colisiones preservando orden e idempotente).
  - `design/` queda ignorado en `.gitignore` (prototipos solo locales, nunca se suben a GitHub).
- **CLI interactivo de superadmin (`backend/`):**
  - `bun run create-superadmin` (`backend/src/cli/create-superadmin.ts`) solicita nombre completo, usuario y contraseña oculta de forma interactiva en consola (sin flags ni variables `SUPERADMIN_*` en `.env`), con soporte seguro tanto en TTY (filtrado de secuencias ANSI, `Ctrl+C`/`Ctrl+D`/EOF restaurando modo terminal) como en entrada entubada.
- **Android (`android/`):**
  - Clean Architecture + MVVM (UDF) por feature (`core/`, `feature/auth/`, `feature/entries/`, `feature/admin/`, `di/AppContainer.kt`).
  - Offline-first con Room (`work_entries` con índice único `(user_id, entry_type, work_date)` y reemplazo mensual atómico `@Transaction`), WorkManager sync y recordatorio diario inteligente.
  - Sesión cifrada con Android Keystore AES-256-GCM, rotación de refresh token single-flight (`Mutex`), purga de caché local entre usuarios en login y logout, `cleartextTrafficPermitted="false"` en release.
  - Interfaz `Claro solar` (130% fijo, `Atkinson Hyperlegible Next` offline) con tres mundos: Horas (verde agrícola), Días (ocre cálido) y Consola Superadmin (pizarra profunda `#1B2A38` / `#1F3A52`), editor guiado `1-99` con `0dp` de desplazamiento vertical y textos 100% en `strings.xml`.
  - Reporte `Enviar al jefe` generado como **imagen PNG estilo cuaderno rayado** de altura dinámica (`NotebookReportLayout` + `NotebookReportBitmapRenderer` + `FileProvider`), encabezado `APELLIDO NOMBRE` centrado, `HORAS/DÍAS EXTRAS - MES AÑO`, tabla `FECHA (DD/MM/AAAA) | LOTE`, pie `Total: N`, escalado seguro contra límites de textura/OOM y botón único `Enviar por WhatsApp`.
- **Separación limpia de `.env` (estilo `DawerTech`, compatible con `infra-vps-tecnomovil`):**
  - `backend/.env` (`backend/.env.example`): ejecución directa con `cd backend` y `bun dev` (`bun --watch src/main.ts`), conectado a PostgreSQL local (`127.0.0.1:5432`).
  - `android/.env` (`android/.env.example`): `ANDROID_DEBUG_API_BASE_URL` para builds `debug` sobre WiFi LAN sin `adb reverse`.
  - `deploy/deploy-dev/.env` (`deploy/deploy-dev/.env.example`) + `deploy/deploy-dev/compose.yml`: prueba de portabilidad de la imagen Docker en local (`network_mode: host`, sin contenedor `db` duplicado).
  - `deploy/deploy-produccion/.env.example`: referencia para `/srv/apps/dhextras/.env` en el VPS.
  - `.dockerignore` excluye `**/.env` y `**/.env.*`.

---

## 3. Próximos Pasos

1. **Aplicar migración `002` en PostgreSQL local y probar CLI:** ejecutar `bun run migrate` (y `bun run create-superadmin` si aplica) dentro de `backend/`.
2. **Instalar `app-debug.apk` y validar en teléfono físico:** reconectar ADB WiFi, instalar el APK actualizado y probar editor de lotes `1-99` sin cero inicial, separador `y`, modo offline/avión y resincronización, envío por WhatsApp de la imagen cuaderno, recordatorios y consola Superadmin.
3. Ajustar cualquier detalle reportado por el usuario y ejecutar commit + push + PR de `feat/android-app` -> `main`.
4. **Fase de producción (VPS Tecnomovil + APK Release):**
   - Confirmar dominio público de la API (`dominios: { api: ... }`) y par de puertos en `infra-vps-tecnomovil/projects.yml` (sugerido `8141`/`8142`).
   - Provisionar base de datos y `/srv/apps/dhextras/.env` en el VPS, desplegar vía `.github/workflows/deploy.yml` y crear el superadmin inicial interactivo con `docker exec -it dhextras-<color>-app-1 bun run create-superadmin`.
   - Definir ícono/logo final de la app (si aplica), firmar el APK release con keystore fuera del repo apuntando a la URL HTTPS real (`-PDHEXTRAS_API_BASE_URL=https://...`) y distribuir el APK.
