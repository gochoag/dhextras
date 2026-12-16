# AGENTS.md — Reglas y Arquitectura del Proyecto `dhextras`

Este documento define las normas obligatorias para cualquier agente de IA y colaborador que trabaje en **dhextras** (app móvil Android para registrar horas extras y días extras por lote, con respaldo en PostgreSQL mediante API en Bun).

---

## 1. Control de Versiones (Git de Solo Lectura y Flujo de Ramas)

- **Prohibido ejecutar comandos Git de escritura.** El agente únicamente puede usar comandos de lectura (`git status`, `git diff`, `git log`, `git show`, `git branch` sin crear/borrar).
- Quedan estrictamente prohibidos: `git init`, `git add`, `git commit`, `git push`, `git pull`, `git checkout`, `git switch`, `git branch <nombre>`, `git merge`, `git rebase`, `git reset`, `git stash`, `git tag`, `git cherry-pick`.
- **Recomendación obligatoria de comandos Git:** siempre que toque realizar una operación de escritura en Git (crear/cambiar rama, preparar archivos, hacer commit, subir rama o preparar un PR), el agente debe entregar al usuario los **comandos exactos listos para copiar y ejecutar**, incluyendo un mensaje de commit claro con título (Conventional Commits) y resumen descriptivo de los cambios realizados.
- **`main` es producción.** Todo desarrollo se realiza en ramas dedicadas (`feat/...`, `fix/...`, `design/...`, `chore/...`), pasa por Pull Request (PR), verificación automática en verde y merge ejecutado por el usuario.
- Si el repositorio se encuentra en `main` antes de implementar cambios de proyecto, el agente debe avisar al usuario para que cree o cambie a una rama de trabajo (entregándole los comandos recomendados).

---

## 2. Verificación Previa del Entorno (Docker WSL, ADB WiFi y Backend Local)

Antes de iniciar trabajo que dependa de infraestructura local, del backend local o del teléfono físico, el agente debe verificar el estado de:

1. **Docker en WSL** (`docker info` / `wsl -e sh -c 'docker info'`).
2. **ADB WiFi** (`adb devices`).
3. **Backend local** (`http://127.0.0.1:<DEV_API_PORT>/health`).

Si Docker está apagado, el celular no aparece conectado por ADB o el backend local no está encendido, el agente debe **informar inmediatamente al usuario para que lo encienda o reconecte**. **Prohibido que el agente levante su propia instancia del servidor backend en paralelo** (evita conflictos de puertos y servidores duplicados entre el usuario y el agente).

---

## 3. Perfil del Público Objetivo y Usabilidad (Material Design 3 Senior-First)

La aplicación está diseñada para **adultos mayores (>50 años)** con experiencia digital muy básica (usan Facebook o TikTok de forma elemental, pero no pueden redactar ni enviar un correo por Gmail). La usabilidad tiene prioridad absoluta sobre adornos visuales.

Principios obligatorios en todo diseño e implementación:

- **Máxima legibilidad y alto contraste:** Material Design 3 con paleta de alto contraste (objetivo WCAG AAA `>= 7:1` en textos principales y controles clave; nunca texto gris tenue sobre fondo claro). Tamaños de fuente generosos (`>= 18sp` cuerpo, `>= 22sp` títulos) respetando el escalado de fuente del sistema Android sin cortar ni solapar contenido.
- **Botones grandes y sin ambigüedad:** altura mínima táctil de `56dp–64dp` en acciones principales, separación amplia entre botones para evitar toques accidentales, y **siempre icono + etiqueta clara en español** (nunca iconos solos sin texto).
- **Formularios guiados y sin fricción:** una tarea principal por pantalla o paso; preferir selección táctil antes que escritura libre (por ejemplo, accesos directos de fecha "Hoy / Ayer" y selector guiado de lotes `[Letra][Número]`); vista previa exacta del registro antes de guardar.
- **Tolerancia a errores y confirmación clara:** confirmaciones visuales inconfundibles al guardar, opción sencilla de deshacer o corregir, y mensajes en español cotidiano sin jerga técnica (prohibido mostrar códigos HTTP, "token", "sync", "null" o mensajes en inglés).
- **Resiliencia ante falta de señal (offline-first):** el usuario debe poder registrar su jornada aunque no tenga internet; la app guarda localmente y respalda automáticamente en PostgreSQL cuando vuelve la conexión, mostrando el estado de respaldo en lenguaje simple ("Guardado y respaldado" / "Guardado en el teléfono, esperando internet").

---

## 4. Alcance de Plataforma (Solo APK Android)

- El producto final es **exclusivamente una aplicación nativa Android distribuida como APK** (Kotlin + Jetpack Compose + Material Design 3).
- **No existe aplicación web de producción.**
- Los prototipos visuales creados en `design/` sirven únicamente para revisión y aprobación local; nunca se despliegan como web pública.

---

## 5. Arquitectura Basada en Prototipos (`design/`)

Ninguna pantalla ni flujo puede pasar al código Android sin aprobación previa del usuario sobre su prototipo.

### 5.1 Trazabilidad obligatoria
- Todos los prototipos viven localmente en `design/` (**ignorado por Git en `.gitignore`; nunca se sube a GitHub**) y se registran en `design/INDEX.md`.
- Cada prototipo tiene un **ID único** (`PROTO-001`, `PROTO-002`, ...), **fecha** (`YYYY-MM-DD`) y **versión** (`v1`, `v2`, ...).
- Convención de carpeta: `design/YYYY-MM-DD_PROTO-XXX_<slug>/v1/`, `v2/`, etc.
- Cada prototipo debe mostrar de forma discreta (fuera del marco móvil simulado) su `ID`, `Fecha` y `Versión` para poder referenciar cualquier versión anterior sin ambigüedad.

### 5.2 Servidores de prototipo en vivo
- Para revisar un prototipo, el agente levanta el/los servidor(es) local(es) necesario(s) (ej. con Bun) y entrega la URL local al usuario.
- **Durante iteraciones o cambios solicitados:** el agente aplica las modificaciones **sin detener** los servidores de prototipo que están corriendo.
- **Al aprobar el usuario:** el agente **apaga** el/los servidor(es) del prototipo, actualiza el estado a `aprobado` en `design/INDEX.md` y recién entonces traslada el diseño al proyecto Android.

### 5.3 Protocolo `"rebobinar"`
- Si el usuario escribe la palabra **`rebobinar`**, el agente debe:
  1. Detener el servidor del prototipo activo.
  2. Desechar por completo ese prototipo y todas sus versiones (eliminando sus archivos de `design/` y registrando en `design/INDEX.md` que ese ID fue rebobinado).
  3. Diseñar un nuevo prototipo con nuevo ID y un **enfoque radicalmente diferente** (sin reciclar la estructura descartada).

---

## 6. Arquitectura de Software y Patrones Senior

El código debe ser modular, predecible y fácil de cambiar: modificar una regla de negocio, un proveedor o una pantalla no debe requerir tocar decenas de archivos ni causar regresiones en módulos ajenos.

Principios obligatorios: **SOLID**, **DRY** (sin duplicar reglas de negocio y sin sobre-ingeniería innecesaria), **KISS**, **YAGNI** y **Clean Architecture**.

### 6.1 Android (`android/` — Kotlin + Jetpack Compose + Material 3)
- **Clean Architecture + MVVM con flujo unidireccional de datos (UDF)**, organizado por *feature* (`core/` + `feature/<feature>/`):
  - `domain/`: entidades puras, value objects (ej. `LotCode`, `WorkEntry`), reglas de validación, interfaces de repositorio y casos de uso (`UseCase`). Sin dependencias de Android, Room ni red.
  - `data/`: implementación de repositorios, Room (offline-first + cola de sincronización), cliente HTTP (DTOs aislados + mappers explícitos hacia `domain`), almacenamiento cifrado de sesión.
  - `presentation/`: `ViewModel` exponiendo `StateFlow<UiState>` inmutable + eventos sellados, separando `<Feature>Screen` (conectada al ViewModel) de `<Feature>Content` (stateless y testeable).
- Inyección de dependencias para invertir dependencias y facilitar pruebas.
- Errores modelados con tipos sellados (`sealed interface`), evitando excepciones silenciosas o estados imposibles.

### 6.2 Backend (`backend/` — Bun + TypeScript)
- **Arquitectura Hexagonal / Clean Architecture** por módulo (`src/modules/<module>/` + `src/shared/`):
  - `domain/`: entidades, value objects, errores de dominio tipados e interfaces de puertos (repositorios/servicios).
  - `application/`: casos de uso puros desacoplados del framework HTTP y del driver de PostgreSQL.
  - `infrastructure/`: controladores/rutas HTTP delgados con validación estricta de esquemas en bordes, repositorios PostgreSQL parametrizados, middleware (auth, rate limit, request logging, error mapper).
- Ningún controlador accede directamente a SQL; ningún caso de uso depende de objetos HTTP (`Request`/`Response`).

### 6.3 Base de Datos (`bd/` — PostgreSQL 17)
- Esquema normalizado, restricciones explícitas (`NOT NULL`, `CHECK`, `UNIQUE`, `FOREIGN KEY`), índices acordes a consultas reales y migraciones SQL versionadas en `bd/migrations/`.
- Todas las migraciones deben ser **compatibles hacia atrás** para convivir durante despliegues azul/verde sin cortes (ver sección 7).

---

## 7. Reglas de Despliegue en el VPS Tecnomovil

Fuentes autoritativas del servidor:
- `C:\Users\Alex2\Documents\Visual Code\Python\infra-vps-tecnomovil` (guías `00`, `02`, `03`, `plantillas/`, `herramientas/vps-check`, `projects.yml`)
- `C:\Users\Alex2\Documents\Visual Code\Python\vps-tecnomovil-admin`

### 7.1 Forma del proyecto y estructura obligatoria
- Forma en `projects.yml`: **Solo API** (`dominios: { api: <dominio> }`, 1 par de puertos `81N1`/`81N2` asignado/confirmado por el admin, `base: postgres`, `salud: /health`).
- Estructura obligatoria de despliegue:
  - `deploy/deploy-dev/` (`compose.yml` con `postgres:17` en `127.0.0.1:5433:5432`, `.env.example`)
  - `deploy/deploy-produccion/` (`compose.yml`, `.env.example`, `README.md`)
  - `.github/workflows/deploy.yml` invocando `JuanRZAR/infra-vps-tecnomovil/.github/workflows/deploy.yml@v1`

### 7.2 Las 8 reglas obligatorias (`vps-check`)
El archivo `deploy/deploy-produccion/compose.yml` debe pasar `vps-check` sin errores:
1. Servicio principal `app` con `image: ${IMAGE}` (sin `build:`).
2. Único puerto permitido: `"127.0.0.1:${HOST_PORT}:8000"`.
3. `app` incluye `healthcheck` con una herramienta existente dentro de la imagen final y `restart: unless-stopped`.
4. Ejecución como usuario sin privilegios `user: "10001:10001"`, `read_only: true`, `tmpfs: [/tmp]`, `pids_limit: 200`, `stop_grace_period: 20s`, `security_opt: ["no-new-privileges:true"]`, `cap_drop: [ALL]`.
5. Prohibidos: `privileged`, `network_mode: host`, `pid`, `cap_add`, `devices`, `docker.sock`, `container_name`.
6. Si existieran volúmenes, solo bajo `/srv/apps/${PROYECTO}/data/`.
7. Variables mediante `env_file: /srv/apps/${PROYECTO}/.env`; cero secretos en compose o Dockerfile.
8. Red externa `infra` (`external: true`) para conectar al PostgreSQL 17 compartido (`postgres:5432`). Servicio `migrate` opcional con `profiles: ["migrate"]`, `image: ${IMAGE}`, `user: "10001:10001"`, `env_file` y `networks: [infra]`.

### 7.3 Requisitos de runtime, rendimiento y operación en VPS
- **Dockerfile multi-etapa** + `.dockerignore`, imagen ligera (ideal `< 500 MB`), servidor de producción (nunca modo dev), escucha en `0.0.0.0:8000`, manejo limpio de `SIGTERM` en `< 20s`.
- **Endpoint `GET /health`:** responde HTTP `200` en `< 100 ms`, sin autenticación, sin datos sensibles y **sin consultar la base de datos ni servicios externos**; debe funcionar en CI con `env_prueba` sin BD ni secretos reales.
- **PostgreSQL 17 compartido:** límite de **20 conexiones** por rol de proyecto (`pool * workers * 2 < 20` considerando convivencia azul/verde), `statement_timeout = 30s`, `idle_in_transaction_session_timeout = 60s`.
- **Migraciones sin cortes (azul/verde):** columnas nuevas con default/nullables; renombrar/eliminar en dos despliegues; `CREATE INDEX CONCURRENTLY` en tablas grandes.
- **Cloudflare + nginx:** HTTPS termina antes del contenedor (`X-Forwarded-Proto: https`); **nunca** redirigir a HTTPS desde el backend. La IP real del cliente llega en `X-Real-IP` (y `CF-Connecting-IP`).
- **Logs y recursos:** escribir logs únicamente a `stdout` en nivel `INFO` (Docker rota a 30 MB); nunca escribir archivos dentro del contenedor; paginar toda lista; acotar cualquier caché en memoria.
- **Validación previa al despliegue:** ejecutar `vps-check`, `hadolint`, `Trivy` (cero vulnerabilidades críticas con solución) y pruebas de carga/consumo con `oha` (sin OOM, sin reinicios, sin fugas de memoria entre dos cargas consecutivas, p95 razonable).

---

## 8. Seguridad

- **Cero secretos en el repositorio:** nunca guardar contraseñas, tokens, claves JWT, URLs con credenciales ni `.env` reales en el código, Dockerfile, compose o APK.
- **Contraseñas y sesiones:** hash robusto con **Argon2id** (`Bun.password`); access tokens cortos + refresh tokens rotatorios almacenados hasheados en BD con revocación individual o global (esencial para cerrar sesión ante robo de celular y recuperar cuenta en otro equipo).
- **Protección contra fuerza bruta:** rate limiting en login y recuperación usando `X-Real-IP` + identificador de cuenta (Cloudflare Bot Fight Mode está desactivado en el VPS).
- **Integridad de datos y autorización:** SQL 100% parametrizado, validación estricta de esquemas de entrada, aislamiento obligatorio por `user_id` en toda consulta y mutación (prevención de IDOR).
- **Seguridad móvil (Android):** tokens cifrados con Android Keystore / EncryptedSharedPreferences; solo HTTPS en producción (`cleartextTrafficPermitted="false"`); prohibido loguear contraseñas, tokens o datos personales; R8/ofuscación en builds release.

---

## 9. Separación Estricta de Idiomas

- **Inglés (100%):** todo lo interno que el usuario final NO ve — código fuente (clases, funciones, variables, paquetes, rutas API, claves JSON, tipos), base de datos (tablas, columnas, índices, constraints, migraciones, scripts), logs técnicos, tests y comentarios de código.
- **Español (100%):** todo lo visible por el usuario final — interfaz Android (centralizado en `strings.xml`, prohibido hardcodear texto en Composables), prototipos de `design/`, botones, formularios, alertas/recordatorios, mensajes de estado y mensajes de error visibles.
- **Error prohibido — mezclar idiomas:** no se permite Spanglish ni mezcla en ningún nivel (ej. incorrecto: `guardarUser`, `getLotesByFecha`, `lote_code`, o en UI "Hacer Login", "Sync completado"). En código usar inglés puro (`WorkEntry`, `LotCode`, `saveWorkEntry`) y en UI español natural (`Iniciar sesión`, `Respaldo completo`, `Guardar registro`).

---

## 10. Pruebas Obligatorias y Jurado Revisor Neutral

- **Sin tests no hay entrega válida.** Toda lógica de dominio, caso de uso, repositorio, endpoint API, migración crítica y flujo clave de UI debe contar con pruebas automatizadas ejecutadas y en verde.
- **Revisión obligatoria por subagente neutral (Jurado de Tests):**
  - Todo bloque de pruebas escrito o modificado debe enviarse a un subagente independiente y neutral para auditoría.
  - El jurado revisa objetivamente: cobertura de reglas de negocio y casos borde, calidad real de las aserciones (detectando tests superficiales o tautológicos), mocks excesivos que oculten fallos reales, pruebas de autorización/seguridad y determinismo.
  - **Regla de no intervención:** el agente principal **NO puede intervenir, discutir, criticar ni juzgar al jurado**. Debe revisar objetivamente los hallazgos reportados, corregir sus tests (y/o el código bajo prueba) si se equivocó y volver a someter a validación hasta quedar limpio.

---

## 11. Comunicación: Preguntar Antes que Suponer y Validar Antes de Entregar

- **Preguntar antes que suponer:** cuando una regla de negocio, flujo de usuario, formato de datos o decisión técnica no esté definida explícitamente, el agente debe preguntar al usuario ofreciendo opciones claras y una recomendación fundamentada.
- **Validar antes de entregar:** antes de reportar una tarea como completada, ejecutar pruebas, compilaciones, verificadores (`vps-check`, linters) y revisión del jurado neutral, reportando resultados reales y verificados.

---

## 12. Memoria y Continuidad entre Sesiones

Para retomar trabajo en sesiones nuevas sin perder contexto:

1. **Al iniciar cualquier sesión nueva**, leer en orden:
   - `STATUS.md` (estado compartido del proyecto en Git: hitos completados, rama actual, pendientes y decisiones abiertas; **cero secretos, cero contraseñas y cero IPs privadas**).
   - `.local/MEMORY.md` si existe en el equipo (memoria local **ignorada por Git** con puertos locales, IP LAN de pruebas, dispositivo físico conectado y credenciales locales de desarrollo).
2. **Al cerrar un hito o cambio relevante**, actualizar `STATUS.md` (solo información segura para Git) y `.local/MEMORY.md` (solo datos propios del equipo local). Nunca copiar credenciales ni datos de `.local/MEMORY.md` hacia archivos versionados.
