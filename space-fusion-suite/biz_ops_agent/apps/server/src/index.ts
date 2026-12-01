import { serve } from "@hono/node-server";
import { Hono, type Context } from "hono";
import { cors } from "hono/cors";
import { loadAppConfig } from "./config.js";
import { createAgentRoutes } from "./routes/agent.js";
import { mountSpa, resolvePublicDir } from "./static.js";
import { applyTlsTrust } from "./tls.js";

const config = loadAppConfig();
// 必须在任何出站请求之前设置证书信任
applyTlsTrust(config);
const app = new Hono();
const listenHost = config.server.host ?? "0.0.0.0";
const rootPath = config.rootPath ?? "";

const corsOrigins = Array.isArray(config.server.corsOrigin)
  ? config.server.corsOrigin
  : [config.server.corsOrigin];

function isAllowedOrigin(origin: string): boolean {
  if (corsOrigins.includes(origin)) return true;
  try {
    const { hostname } = new URL(origin);
    if (hostname === "localhost" || hostname === "127.0.0.1") return true;
    // 放行常见内网段，便于用本机 IP 访问
    if (/^10\.\d{1,3}\.\d{1,3}\.\d{1,3}$/.test(hostname)) return true;
    if (/^192\.168\.\d{1,3}\.\d{1,3}$/.test(hostname)) return true;
    if (/^172\.(1[6-9]|2\d|3[0-1])\.\d{1,3}\.\d{1,3}$/.test(hostname)) {
      return true;
    }
  } catch {
    return false;
  }
  return false;
}

app.use(
  "*",
  cors({
    origin: (origin) => {
      if (!origin) return corsOrigins[0];
      return isAllowedOrigin(origin) ? origin : corsOrigins[0];
    },
    allowHeaders: ["Content-Type", "Authorization"],
    allowMethods: ["GET", "POST", "OPTIONS"],
  }),
);

const healthHandler = (c: Context) =>
  c.json({
    ok: true,
    mode: "fullstack",
    host: listenHost,
    bizOpsBaseUrl: config.bizOps.baseUrl,
    publicDir: resolvePublicDir(),
    rootPath,
  });

app.get("/health", healthHandler);
if (rootPath) {
  app.get(`${rootPath}/health`, healthHandler);
}

// nginx 可能透传 /biz-ops-agent 前缀，也可能剥离它，两种都挂载
const agentRoutes = createAgentRoutes(config);
app.route("/api/agent", agentRoutes);
if (rootPath) {
  app.route(`${rootPath}/api/agent`, agentRoutes);
}

// API 注册后再挂静态站，实现前后端一体（单端口）
mountSpa(app, resolvePublicDir(), rootPath);

serve(
  { fetch: app.fetch, port: config.server.port, hostname: listenHost },
  (info) => {
    const port = info.port;
    console.log(
      `[server] listening on ${listenHost}:${port} (bizOps=${config.bizOps.baseUrl})`,
    );
    console.log(`[server] local  http://localhost:${port}/?token=YOUR_TOKEN`);
    console.log(
      `[server] lan    http://10.67.206.150:${port}/?token=YOUR_TOKEN`,
    );
  },
);
