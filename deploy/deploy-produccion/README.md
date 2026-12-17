# Despliegue de producción de `dhextras` (VPS Tecnomovil)

- **Forma en `projects.yml`:** Solo API (`dominios: { api: dhextras.ochylabs.top }`, puertos `[8141, 8142]`, `base: postgres`, `salud: /health`).
- **Imagen:** construida desde `backend/Dockerfile` (contexto `.`) por GitHub Actions en `oven/bun:1-alpine`, usuario sin privilegios `10001:10001`, sistema de archivos `read_only: true`.
- **Salud:** `GET /health` responde `200 {"status":"ok"}` en `< 100 ms` sin base de datos ni autenticación.
- **Healthcheck en contenedor:** usa `bun -e "fetch('http://127.0.0.1:8000/health')..."` (herramienta incluida en la imagen final, sin instalar `curl` ni `wget`).
- **Base de datos:** PostgreSQL 17 compartido en la red externa `infra` (`postgres:5432`). Límite de pool por instancia: `PG_POOL_MAX=8` (`8 * 1 worker * 2 copias azul/verde = 16 < 20`).
- **Migraciones:** servicio `migrate` (`profiles: ["migrate"]`) ejecuta `bun run src/shared/infrastructure/db/migrate.ts` sobre `bd/migrations/`. Todas las migraciones son compatibles hacia atrás para despliegue azul/verde.

## Variables (`/srv/apps/dhextras/.env` en el VPS)

| Variable | Para qué | Quién la genera |
|---|---|---|
| `DATABASE_URL` | Cadena de conexión a PostgreSQL 17 compartido (`postgres:5432`) | admin (`vps-new-db`) |
| `JWT_SECRET` | Clave HMAC-SHA256 para firmar access tokens (mínimo 32 caracteres) | admin (`openssl rand -base64 48`) |
| `APP_TIMEZONE` | Zona horaria operativa para día/mes actual (recomendado `America/Guayaquil`) | admin |
| `PG_POOL_MAX` | Máximo de conexiones por instancia (`8`, mantiene `8 * 2 < 20`) | admin |
| `ACCESS_TOKEN_TTL_SECONDS` | Duración del access token en segundos (por defecto `900`) | admin |
| `REFRESH_TOKEN_TTL_DAYS` | Duración del refresh token rotatorio en días (por defecto `30`) | admin |
| `LOG_LEVEL` | Nivel de logs a `stdout` (`INFO`, `WARN` o `ERROR`; por defecto `INFO`) | admin |
| `TRUST_PROXY` | Confía en `CF-Connecting-IP` / `X-Real-IP` de Cloudflare + nginx (`true`) | admin |

## Operación en el VPS (aprovisionamiento del Superadmin por CLI)

No existe registro público de cuentas. Para crear (o rotar la clave de) la cuenta `superadmin` inicial de forma interactiva dentro del contenedor activo (`vps-status` muestra el color activo `azul` o `verde`):

```bash
docker exec -it dhextras-<color>-app-1 bun run create-superadmin
```

## Alta en el VPS (resumen)
1. Registrar `dhextras` en `infra-vps-tecnomovil/projects.yml` (`dhextras.ochylabs.top`, puertos `[8141, 8142]`).
2. Crear registro DNS `A` `dhextras` (Proxied) en Cloudflare bajo `ochylabs.top` (reutiliza certificado Origin `*.ochylabs.top`).
3. Ejecutar `sudo vps-new-project dhextras` en el VPS, rellenar `/srv/apps/dhextras/.env` y autorizar la clave SSH de CI.
4. Cargar los 7 secrets de GitHub Actions en `gochoag/dhextras` y hacer merge a `main`.
5. Crear el superadmin interactivo con `docker exec -it dhextras-<color>-app-1 bun run create-superadmin`.
