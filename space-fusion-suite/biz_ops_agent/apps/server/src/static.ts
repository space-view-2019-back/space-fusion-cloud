import { existsSync } from "node:fs";
import { readFile } from "node:fs/promises";
import { dirname, join, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";
import type { Context, Hono } from "hono";
import { getMimeType } from "hono/utils/mime";
import { serveStatic } from "@hono/node-server/serve-static";

/**
 * 前端构建产物目录：apps/server/public
 * （vite outDir 指向此处；相对本文件：src/../public 或 dist/../public）
 */
export function resolvePublicDir(): string {
  const here = dirname(fileURLToPath(import.meta.url));
  return resolve(here, "../public");
}

/**
 * 去掉 rootPath 前缀，得到站点内路径。
 * rootPath 为空时原样返回。
 */
function stripRoot(path: string, rootPath: string): string {
  if (!rootPath) return path;
  if (path === rootPath) return "/";
  if (path.startsWith(`${rootPath}/`)) return path.slice(rootPath.length);
  return path;
}

/**
 * 按 rootPath 改写 index.html：
 *   1) 根绝对路径（/assets/...）加上 rootPath 前缀（已带前缀的不重复加）；
 *   2) 注入 window.__ROOT_PATH__，供前端拼接 API 地址。
 */
function renderIndex(raw: string, rootPath: string): string {
  let html = raw;
  if (rootPath) {
    html = html.replace(/(src|href)="(\/[^"]*)"/g, (match, attr, path) =>
      path.startsWith(`${rootPath}/`) ? match : `${attr}="${rootPath}${path}"`,
    );
  }
  const inject = `<script>window.__ROOT_PATH__=${JSON.stringify(rootPath)};</script>`;
  return html.replace("</head>", `${inject}</head>`);
}

/**
 * 改写 JS/CSS 内部的绝对资源引用（Vite 代码分包产物里的 "/assets/xxx.js"），
 * 使其在子路径部署下同样带上 rootPath 前缀。
 */
function renderAssetBody(raw: string, rootPath: string): string {
  if (!rootPath) return raw;
  return raw.replace(/(["'(])\/assets\//g, `$1${rootPath}/assets/`);
}

/**
 * 托管 Vite 构建产物，并做 SPA fallback（非 /api、/health 回 index.html）。
 * rootPath 非空时，同时支持带前缀与不带前缀两种访问路径。
 */
export function mountSpa(app: Hono, publicDir: string, rootPath = ""): void {
  const indexHtml = join(publicDir, "index.html");
  const hasFrontend = existsSync(indexHtml);

  if (!hasFrontend) {
    console.warn(
      `[static] 未找到前端产物：${indexHtml}。请先执行 npm run build（或 npm run build:web）`,
    );
    const notBuilt = (c: Context) =>
      c.text(
        "前端未构建。请在仓库根目录执行：npm run build 后，再 npm start",
        503,
      );
    app.get("/", notBuilt);
    if (rootPath) {
      app.get(rootPath, notBuilt);
      app.get(`${rootPath}/`, notBuilt);
    }
    return;
  }

  let cachedHtml: string | null = null;
  const loadIndex = async (): Promise<string> => {
    if (cachedHtml === null) {
      cachedHtml = renderIndex(await readFile(indexHtml, "utf8"), rootPath);
    }
    return cachedHtml;
  };

  // index.html 由本进程改写后返回（资源地址带 rootPath），不走 serveStatic
  app.get("/", async (c) => c.html(await loadIndex()));
  app.get("/index.html", async (c) => c.html(await loadIndex()));
  if (rootPath) {
    app.get(rootPath, async (c) => c.html(await loadIndex()));
    app.get(`${rootPath}/`, async (c) => c.html(await loadIndex()));
    app.get(`${rootPath}/index.html`, async (c) => c.html(await loadIndex()));
  }

  // JS/CSS 内的 Vite 分包绝对路径（/assets/xxx.js）需带 rootPath 前缀
  const textAssets = new Map<string, string>();
  if (rootPath) {
    app.use("/*", async (c, next) => {
      const path = stripRoot(c.req.path, rootPath);
      if (!/\.(js|mjs|css)$/.test(path)) return next();
      const filePath = resolve(publicDir, path.replace(/^\/+/, ""));
      if (!filePath.startsWith(resolve(publicDir) + sep)) return next();
      let body = textAssets.get(filePath);
      if (body === undefined) {
        try {
          body = renderAssetBody(await readFile(filePath, "utf8"), rootPath);
        } catch {
          return next();
        }
        textAssets.set(filePath, body);
      }
      c.header("Content-Type", getMimeType(filePath) ?? "text/plain");
      return c.body(body);
    });
  }

  // root 使用相对 cwd 的路径时不稳定；改为绝对路径
  app.use(
    "/*",
    serveStatic({
      root: publicDir,
      rewriteRequestPath: (path) => stripRoot(path, rootPath),
    }),
  );

  app.get("*", async (c) => {
    const path = stripRoot(c.req.path, rootPath);
    // 接口、健康检查与静态资源不回落 SPA
    if (
      path.startsWith("/api") ||
      path === "/health" ||
      path.includes("/assets/")
    ) {
      return c.notFound();
    }
    return c.html(await loadIndex());
  });

  console.log(
    `[static] SPA mounted from ${publicDir}${rootPath ? ` (rootPath=${rootPath})` : ""}`,
  );
}
