import { loadConfig } from "./shared/config";
import { createApp } from "./shared/infrastructure/http/app";
import { StdoutLogger } from "./shared/infrastructure/logger";

const config = loadConfig();
const logger = new StdoutLogger(config.logLevel);
const app = createApp(config, { logger });

const server = Bun.serve({
  hostname: "0.0.0.0",
  port: config.port,
  fetch(request, bunServer) {
    const socketIp = bunServer.requestIP(request)?.address ?? null;
    return app.fetch(request, socketIp);
  },
});

logger.info("server_started", {
  hostname: "0.0.0.0",
  port: server.port,
  timezone: config.appTimezone,
  databaseConfigured: Boolean(config.databaseUrl),
});

let shuttingDown = false;
async function shutdown(signal: string): Promise<void> {
  if (shuttingDown) return;
  shuttingDown = true;
  logger.info("server_shutting_down", { signal });
  try {
    await server.stop(false);
    await app.close();
    logger.info("server_stopped", { signal });
    process.exit(0);
  } catch (error) {
    logger.error("server_shutdown_error", { signal, error });
    process.exit(1);
  }
}

process.on("SIGTERM", () => void shutdown("SIGTERM"));
process.on("SIGINT", () => void shutdown("SIGINT"));
