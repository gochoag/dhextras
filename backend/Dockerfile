# Multi-stage production Dockerfile for DH Extras API (Bun + TypeScript).
# Build context: repository root (.) so bd/migrations is bundled cleanly.

FROM oven/bun:1-alpine AS build
WORKDIR /app

COPY backend/package.json backend/bun.lock ./
RUN bun install --frozen-lockfile --production

COPY backend/src ./src
COPY bd/migrations ./migrations

FROM oven/bun:1-alpine
WORKDIR /app

ENV NODE_ENV=production \
    PORT=8000 \
    MIGRATIONS_DIR=/app/migrations \
    LOG_LEVEL=INFO

COPY --from=build /app/node_modules ./node_modules
COPY --from=build /app/package.json ./package.json
COPY --from=build /app/src ./src
COPY --from=build /app/migrations ./migrations

USER 10001:10001
EXPOSE 8000

CMD ["bun", "run", "src/main.ts"]
