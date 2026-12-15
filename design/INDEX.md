# Índice de Prototipos (`design/`)

Registro trazable de todos los prototipos visuales e interactivos de **DH Extras**. Ninguna pantalla pasa al proyecto Android (`android/`) sin aprobación explícita del usuario.

| ID | Fecha | Versión | Flujo / Alcance | Carpeta | Estado | Notas |
|---|---|---|---|---|---|---|
| `PROTO-001` | `2026-12-15` | `v1` | Flujo principal móvil Material Design 3 inicial | `2026-12-15_PROTO-001_flujo-principal-y-lotes/v1/` | `iterado` | Versión inicial revisada por el usuario; reemplazada en iteración por `v2`. |
| `PROTO-001` | `2026-12-15` | `v2` | Flujo simplificado senior-first + consola diferenciada de Superadmin | `2026-12-15_PROTO-001_flujo-principal-y-lotes/v2/` | `iterado` | Solo claro solar, escala nativa grande (130%), botón único `Hoy`, editor sin lotes frecuentes ni textos largos, `Enviar al jefe` abajo y vista Superadmin diferenciada; reemplazada en iteración por `v3`. |
| `PROTO-001` | `2026-12-15` | `v3` | Cero salto en teclado del editor, `Nombre y Apellido`, sin `Sig.` en mes actual e íconos `!` / `X` | `2026-12-15_PROTO-001_flujo-principal-y-lotes/v3/` | `aprobado` | Aprobado por el usuario el 2026-12-15. Quita banner de sin internet dejando solo píldora superior (`✓`, `!`, `X`), oculta `Sig.` en mes actual para trabajador y superadmin, agrega `Nombre y Apellido` al alta de trabajador y elimina el salto de altura en el editor y el desplazamiento que ocultaba `+ Agregar lote` en fechas ya anotadas. |

## Convenciones
- **Servidor en vivo:** `bun run design/server.ts` (puerto local `http://127.0.0.1:4173`).
- **Iteraciones:** Los cambios pedidos por el usuario se aplican en vivo sin detener el servidor del prototipo.
- **Aprobación:** Al aprobar el usuario, se apaga el servidor del prototipo y se actualiza el estado a `aprobado`.
- **Rebobinar:** Si el usuario escribe `rebobinar`, se apaga el servidor, se eliminan todos los archivos/versiones de ese ID y se registra aquí como `rebobinado` antes de crear un nuevo ID con enfoque distinto.
