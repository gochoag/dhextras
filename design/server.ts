import { extname, join, normalize } from "node:path";

const PORT = Number(process.env.PROTO_PORT ?? 4173);
const HOST = process.env.PROTO_HOST ?? "127.0.0.1";
const ROOT_DIR = import.meta.dir;
const DEFAULT_PROTO_PATH = "/2026-12-15_PROTO-001_flujo-principal-y-lotes/v1/";

const MIME_TYPES: Record<string, string> = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".webp": "image/webp",
  ".ico": "image/x-icon",
};

const server = Bun.serve({
  hostname: HOST,
  port: PORT,
  async fetch(request) {
    const url = new URL(request.url);
    let pathname = decodeURIComponent(url.pathname);

    if (pathname === "/" || pathname === "") {
      return Response.redirect(DEFAULT_PROTO_PATH, 302);
    }

    if (pathname.endsWith("/")) {
      pathname = `${pathname}index.html`;
    }

    const safeRelative = normalize(pathname).replace(/^(\.\.[/\\])+/, "").replace(/^[/\\]+/, "");
    const targetPath = join(ROOT_DIR, safeRelative);

    if (!targetPath.startsWith(ROOT_DIR)) {
      return new Response("Forbidden", { status: 403 });
    }

    const file = Bun.file(targetPath);
    if (!(await file.exists())) {
      return new Response("Not Found", { status: 404 });
    }

    const ext = extname(targetPath).toLowerCase();
    return new Response(file, {
      headers: {
        "Content-Type": MIME_TYPES[ext] ?? "application/octet-stream",
        "Cache-Control": "no-store, no-cache, must-revalidate",
      },
    });
  },
});

console.log(`Prototype server listening on http://${server.hostname}:${server.port}${DEFAULT_PROTO_PATH}`);
