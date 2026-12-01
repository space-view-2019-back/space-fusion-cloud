# 业务运营智能体（biz_ops_agent）

React + TypeScript 前端 + Hono + Pi Agent 后端。  
**无数据库**；支持**当前会话内多轮**，每个会话使用不同 `sessionId`；不保留历史会话列表（仅最新一条会话）。调用存量业务 OpenAPI。

功能范围见 [`MVP功能清单.md`](./MVP功能清单.md)；业务接口说明见 [`api-docs/`](./api-docs/)。

---

## 技术方向与硬约束

| 项 | 约定 |
| --- | --- |
| 架构 | React 展示层 → Agent 服务层 → 存量业务 API |
| 部署 | **生产前后端一体**：Hono 单端口同时提供 `/api` 与静态前端；开发可双进程热更新 |
| 通信 | 前端 `POST`，后端返回 **SSE** 流式事件 |
| 会话 | **当前会话多轮**：同一 `sessionId` 连续追问；「新会话」生成新 ID 并丢弃旧上下文；**不保留历史会话列表** |
| 存储 | **无 DB / Redis**；进程内存仅按 token 保留最新一条会话的消息；每次请求新建 Agent 实例，跑完销毁（消息写回会话） |
| 密钥 | Agent 逻辑与模型密钥全部在**后端**；禁止硬编码；前端不引入 Pi Agent、不持有模型密钥、不执行 Agent 循环 |
| 依赖隔离 | 封装 `AgentService` 抽象层，隔离 Pi Agent 原生 API，便于替换内核 |

---

## 总体架构

```
浏览器  http://host:3001/?token=...
    │  静态页（Hono 托管） + POST /api/agent/stream
    │  Header Authorization: <token>
    │  Body { sessionId, question }
    ▼
Hono 一体服务（同端口）
    │  /api/*  Agent
    │  /*      Vite 构建产物 SPA
    │  1) 用 token 拉大模型配置（customDict）
    │  2) 按 token 打开「最新会话」
    │  3) 无意义闲聊 → 直接回能力介绍（不调模型）；否则新建 Agent，跑完写回消息并销毁实例
    │  4) SSE: text / toolCall / done / error / limitReached（不含思考过程）
    ▼
存量业务 OpenAPI（config 中的 baseUrl）
    Header: Authorization: <token>
```

---

## 配置

### 1. 业务 API 地址（配置文件）

实际请求根地址写入仓库配置文件（不要写死在业务代码里）：

- 文件：[`config/app.config.json`](./config/app.config.json)
- 字段：`bizOps.baseUrl`（示例：`http://10.67.206.11:32101`）
- 业务路径前缀：`bizOps.apiPrefix`（默认 `/space-fusion-biz-ops`）

完整业务接口形如：

`{baseUrl}{apiPrefix}/project/pageQuery`

### 1.1 部署根路径 rootPath（子路径部署）

整站挂在 nginx 子路径下时（如 `https://host:9988/biz-ops-agent/`），配置 `rootPath`：

```json
{
  "rootPath": "/biz-ops-agent"
}
```

- **本地运行留空**（`""`）：前端资源为 `/assets/...`，接口为 `/api/agent/...`
- 生产填 `/biz-ops-agent`：后端返回 `index.html` 时自动改写资源地址为 `/biz-ops-agent/assets/...`，并注入 `window.__ROOT_PATH__`；前端据此拼接接口地址 `/biz-ops-agent/api/agent/...`
- 后端同时挂载带前缀与不带前缀两套路由，nginx **是否剥离前缀都能正常工作**

nginx 示例（`proxy_pass` 带尾斜杠 = 剥离前缀；不带尾斜杠 = 透传前缀）：

```nginx
location /biz-ops-agent/ {
    proxy_pass http://127.0.0.1:3001/;   # 剥离前缀
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-Proto $scheme;
}
```

> 生产包内的 `config/app.config.json` 同样可改 `rootPath`，改完重启即可，无需重新构建前端。

### 1.2 出站 HTTPS 的证书信任（tls）

调用业务 API 若报 `unable to verify the first certificate`，说明**服务端只下发了叶子证书、缺少中间 CA**（Node 不像 curl/浏览器那样会自动补全链）。

根治：让服务端补全证书链（nginx 的 `ssl_certificate` 应指向包含中间证书的 fullchain）。

无法立即修复时，配置 `tls.caFile` 显式信任缺失的中间证书（相对 `config/` 目录）：

```json
{
  "tls": {
    "caFile": "certs/digicert-encryption-everywhere-dv-tls-ca-g2.pem"
  }
}
```

- 追加到 Node 默认信任库，**其余证书仍按默认规则校验**，不是整体跳过校验
- 仓库内已附带 DigiCert 中间证书（`config/certs/`），其签发者 `DigiCert Global Root G2` 本就在 Node 信任库中
- 进程级生效，覆盖 axios 业务调用与模型调用

> `tls.insecureSkipVerify` 会完全跳过证书校验（含主机名校验），仅限自签名测试环境，生产禁止开启。

### 2. 首页 URL 与 Token

前端首页地址固定带 `token` 查询参数，例如：

```text
http://localhost:5173/?token=<用户登录态token>
```

- 前端启动时从 `URLSearchParams` 读取 `token`，仅存内存（`useState` / Zustand），**不写 localStorage**
- 调用后端 Agent 接口时，所有请求统一带：

```http
Authorization: <token>
```

> 注意：值为 token 原文，**不是** `Bearer <token>`。

### 3. 大模型配置拉取（运行时）

每次处理 Agent 请求时，后端用同一 `Authorization: <token>` 调用业务字典接口，初始化本轮大模型：

| 项 | 值 |
| --- | --- |
| 接口 | `POST {baseUrl}{apiPrefix}/customDict/listByLabel` |
| Query | `label=BIZ_OPS_AGNET_CFG`（固定值，与业务侧配置一致） |
| Header | `Authorization: <token>` |
| 请求体 | 无 |

成功条件：`status === true`，且 `info` 为 **JSON 字符串**，解析后形如：

```json
{
  "host": "127.0.0.1",
  "apiKey": "sk-xxxx",
  "model": "hy4"
}
```

| 字段 | 用途 |
| --- | --- |
| `host` | 模型网关地址（Anthropic 协议）。可写根地址，或带 `/v1/chat/completions`、`/v1/messages` 等后缀（服务端会剥掉，最终请求 `{base}/v1/messages`） |
| `apiKey` | 模型服务密钥（仅后端使用，不回传前端） |
| `model` | 模型名 |

拉取失败、`status !== true`、或 `info` 无法解析为上述结构时：SSE 推送 `error` 并终止本轮，不创建 Agent。

### 4. 鉴权统一规范

**所有**对业务 OpenAPI 的调用（含字典、项目、合同等）均携带：

```http
Authorization: <token>
```

前端 → Agent 服务、Agent 服务 → 业务 API，同一规范。

---

## 前端（React + TS + Vite）

- React 18+/19 + TypeScript，开启严格模式；可选 shadcn/ui
- 嵌入友好：客服聊天框布局（顶栏 + 消息区 + 底栏输入），默认铺满容器，便于 iframe / 侧栏嵌套
- 自适应：**按容器宽度**（`container-type: inline-size` + `@container`）而非视口，iframe / 侧栏 / 任意宽度的父容器内均成立
  - 全站尺寸只有**一个长度单位 `--cs-u`**（`clamp(0.875rem, 0.7rem + 0.333cqi, 1.5rem)`），字号、间距、圆角、列宽均为它的倍数，版式比例恒定
    - 容器 1024px → 1u ≈ 14.6px；1440px → 16px；1920px → 17.6px；2560px → 19.7px；**3840px（4K）→ 24px**（基准的 1.5 倍），4K 下不会「字小如蚁」
    - 上下限用 `rem` 表达：浏览器「最小字号」设置仍能整体放大，不被硬性截断
  - 断点分档：`<560px` 整屏铺满 / `560–1023px` 卡片面板 / `1024–1599px` 宽面板 + 居中阅读列 / `1600–2199px` 超宽 / `≥2200px` 铺满画布 + 居中阅读列；断点只覆盖 CSS 变量（`--cs-panel-max`、`--cs-col-ch`、`--cs-bubble-max` 等）
  - 顶栏 / 正文 / 输入区共用 `--cs-col-w`（阅读列宽），宽屏下三者左右对齐，不会各拉各的
  - 高度不写死：`grid-template-rows: auto minmax(0,1fr) auto` + 内部滚动 + `vh` 夹逼，矮窗口（横屏手机、小窗、短 iframe）输入区始终可见
  - 不支持容器查询的引擎自动退回视口媒体查询 + `vw` 单位（`@supports not (container-type: inline-size)`）
- 进入即 `POST /api/agent/bootstrap` 校验 token 并拉模型配置；失败直接展示 **token 异常**
- 状态：`useState`；`sessionId` 与当前会话消息仅内存，**不写 localStorage**
- 新会话：`crypto.randomUUID()` 换新 `sessionId`，清空界面
- 流式：`Fetch` + `ReadableStream` 解析 SSE；可停止生成
  - 增量文本先缓冲、再按 `requestAnimationFrame` 合并提交：一帧只重渲染一次，
    避免每个 token 都触发整段 Markdown 重新解析（长回答时是 O(n²)）
  - 结束/取消/出错时立即冲刷缓冲，尾部文字不丢
- 渲染：客服气泡多轮对话；**助手回复以 Markdown 为主**（`react-markdown` + GFM），流式过程中同步解析展示
  - `MarkdownView` 用 `memo` 包裹：一次流式更新只重解析当前这条消息，历史轮次不受影响
- **不展示模型思考过程**：后端不下发 thinking 增量，前端也不渲染思考面板

**禁止**：前端引入 Pi Agent、持有模型密钥、执行 Agent 循环。

---

## 后端（Hono + Pi Agent + TS）

- Node ≥ 22（Pi Agent 1.5.x 建议 ≥ 22.19）
- 依赖：`@earendil-works/pi-agent-core`、`@earendil-works/pi-ai`、TypeBox、axios
- 业务 baseUrl 来自 `config/app.config.json`；模型 `host` / `apiKey` / `model` 来自字典接口

### Agent 规则

1. 每次请求新建独立 Agent 实例；同 `sessionId` 注入已有消息以支持多轮；执行完销毁实例，消息写回进程内会话  
2. 每个 token **只保留最新一条会话**；`sessionId` 变更即丢弃旧会话（不保留历史会话列表）  
3. 会话历史只保留最近若干轮，并剥离思考块，避免长会话把上下文撑爆、每轮重发全部历史  
   - 历史工具结果按「距今轮数」分级截断：最近一轮留全文，倒数第二轮留摘要，更早只留开头；
     被截断的条目标注「历史工具结果已截断」，模型可重新调用工具取回完整数据
   - 持久化时**剔除系统消息**：系统提示与工具声明由每轮重新生成，
     回放旧系统消息会把它冻结在首次会话的状态  
4. **显式关闭上游思考**：请求固定携带 `thinking:{type:"disabled"}`，模型不产出思考块，也不会有思考块被回放进下一轮  
5. 配置 `maxToolRoundtrips`，限制单次提问内工具调用轮次，防死循环；**轮次用尽后不再直接结束**，而是拦截后续工具调用，让模型基于已有数据收敛出最终答复  
6. 工具基于 OpenAPI 用 TypeBox Schema；`beforeToolCall` 做参数校验与高危写接口拦截；`afterToolCall` 捕获业务 API 异常并包装给模型  
7. SSE 事件：`text` / `toolCall` / `done` / `error`；**模型的思考过程不外泄**，只转发最终正文  
8. 无意义闲聊（`111`、`222`、`你好` 等）不调用模型与工具，直接返回能力介绍（`apps/server/src/agent/capability.ts` 的 `isChitchat` 判定）；
   纯数字的多位重复（`1212`）**不**判为闲聊——它可能是合同/项目编号  
9. **工具结果体量受控**：
   - 明细行默认最多返回 50 行，`truncated` / `returnedCount` 标明是否截断；
     数量与金额等统计口径始终基于全量，可直接引用
   - `search_contracts` 默认只返回摘要，嵌套的「标的 → 节点 → 付款」树需显式传 `includeTree=true`
   - 巡检报告由 `render_report` 读取**会话内缓存的完整巡检结果**出报告，
     不依赖模型把明细行回传，因此报告覆盖全部逾期节点  

### 上下文体积实测（120 份合同、240 个节点的 mock 数据）

| 环节 | 请求体大小 |
| --- | --- |
| 首次提问 | ~8 KB |
| 一次工具调用后 | ~27 KB |
| 巡检 + 报告后 | ~65 KB |
| 8 轮对话后的稳定值 | ~65 KB（不随轮次线性增长） |

### 对外接口

#### `POST /api/agent/bootstrap`

进入聊天界面时立即调用，用 token 拉取大模型配置。

| 项 | 说明 |
| --- | --- |
| Header | `Authorization: <token>`（必填） |
| Body | 无 |
| 成功 | `{ "ok": true, "model": "hy4" }`（不返回 apiKey） |
| 失败 | `{ "ok": false, "message": "token 异常" }`，HTTP 401 |

前端失败时全屏展示 **token 异常**，不进入聊天。

#### `POST /api/agent/stream`

| 项 | 说明 |
| --- | --- |
| Header | `Authorization: <token>`（必填） |
| Body | `{ "sessionId": string, "question": string }` |
| Response | `text/event-stream` |

事件 `data` 为 JSON，例如：

```json
{ "type": "text", "content": "..." }
{ "type": "toolCall", "name": "search_projects", "status": "start" }
{ "type": "done" }
{ "type": "error", "message": "..." }
{ "type": "limitReached", "message": "...", "maxToolRoundtrips": 12 }
```

达到 `maxToolRoundtrips` 时推送 `limitReached`：此时模型已基于已获取的数据给出答复，前端把该提示作为一条附加信息展示，**不阻断当前会话**（可继续追问）。

#### `POST /api/agent/session/reset`

| 项 | 说明 |
| --- | --- |
| Header | `Authorization: <token>`（必填） |
| Body | `{ "sessionId": string }` |
| Response | `{ "ok": true }` |

用于丢弃指定会话上下文；前端点「新会话」时也会换成新的 `sessionId`。

**禁止**：DB/Redis 持久化、缓存多个历史会话、密钥硬编码。

---

## 模型对接

- 使用 **Anthropic Messages 协议**（`anthropic-messages`，请求 `{baseUrl}/v1/messages`）  
- 本轮模型参数以字典返回的 `host` / `apiKey` / `model` 为准（不回传 apiKey）  
- `host` 示例 `http://8.138.255.249:8787/v1/chat/completions` 会规范为 `http://8.138.255.249:8787`  
- 捕获模型报错 → 推送 `error` 并终止本轮

---

## 非功能与质量

- **超时熔断**：Agent、业务 API、模型请求均配置超时（见 `config/app.config.json` 的 `timeouts`）
- **日志**：控制台输出工具调用与异常，**不入库**；
  **敏感信息一律脱敏**——`Authorization` 只打印首尾片段，响应体里的 `apiKey` / `password` 等字段替换为 `***`
- **类型**：全链路 TS 严格模式；新增业务 API 只需新增 Tool，不改主循环
- **安全**：基础提示词注入防护；高危写接口默认拦截

---

## 仓库结构

```text
biz_ops_agent/
├── config/
│   └── app.config.json      # 业务 API 地址与超时等
├── apps/
│   ├── web/                 # React + Vite 前端源码
│   └── server/              # Hono + Pi Agent；public/ 为前端构建产物
├── api-docs/
├── scripts/
│   └── release.mjs          # 生产发布包脚本（npm run release）
├── MVP功能清单.md
└── README.md
```

---

## 本地启动

### 生产一体（推荐验证 / 部署）

```bash
# 需 Node ≥ 22.19
npm install
npm run build    # 先编前端到 apps/server/public，再编后端
npm start        # 单端口 http://localhost:3001
```

打开（本机或局域网）：

```text
http://localhost:3001/?token=YOUR_TOKEN
http://10.67.206.150:3001/?token=YOUR_TOKEN
```

服务默认监听 `0.0.0.0`（见 `config/app.config.json` 的 `server.host`），可用本机 IP 访问。

### 开发双进程（热更新）

```bash
# 终端 1
npm run dev:server

# 终端 2
npm run dev:web
```

打开：

```text
http://localhost:5173/?token=YOUR_TOKEN
http://10.67.206.150:5173/?token=YOUR_TOKEN
```

Vite 已 `host: true`，并代理 `/api` → `127.0.0.1:3001`。CORS 已放行 localhost / 127.0.0.1 / `10.67.206.150` 及常见内网段。

---

## 生产发布包（Linux）

```bash
npm run release
# → release/biz-ops-agent-<version>-linux.tar.gz
```

脚本（[`scripts/release.mjs`](./scripts/release.mjs)）流程：构建前后端 → 组装目录（`config/` + `apps/server/dist` + `apps/server/public` + 生产依赖）→ 打包 tar.gz。

部署：

```bash
tar -xzf biz-ops-agent-<version>-linux.tar.gz
cd biz-ops-agent-<version>
vi config/app.config.json     # 业务地址 / 端口 / 超时
chmod +x start.sh && nohup ./start.sh > logs/app.log 2>&1 &
```

- 依赖已内置，目标机器**无需 npm install**，只需 Node ≥ 22.19
- 包内含 `DEPLOY.md`（环境要求、配置项、验证与排障）

---

## 开发约定（摘要）

1. 业务 API 根地址只改 `config/app.config.json`，不要散落硬编码。  
2. 大模型配置只通过 `label=BIZ_OPS_AGNET_CFG` 的字典接口获取。  
3. 鉴权一律 `Authorization: <token>`。  
4. 每次请求结束销毁 Agent 实例；仅内存保留当前最新会话消息；新会话换新 `sessionId`。  
5. 通过 `AgentService` 访问内核，业务代码不直接依赖 Pi Agent 细节。
