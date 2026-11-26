import express, { Request, Response } from "express";
import { config } from "./config";
import { getErpCookie } from "./erpLogin";

const app = express();
app.use(express.json());

// 简单鉴权中间件
function authMiddleware(req: Request, res: Response, next: Function) {
  const token = req.headers["x-inner-token"];
  if (token !== config.innerToken) {
    return res.status(403).json({ code: 403, message: "非法访问" });
  }
  next();
}

// 对外接口，给其他内部服务调用
app.post("/inner/erp/getRequestHeaders", authMiddleware, async (req: Request, res: Response) => {
  try {
    const { account, password, rememberme } = req.body;
    // 请求体优先, 未传则回落到 .env 中配置的账号
    const finalAccount = account || config.erpAccount;
    const finalPassword = password || config.erpPassword;
    if (!finalAccount || !finalPassword) {
      return res.status(400).json({ code: 400, message: "缺少account或password" });
    }
    const data = await getErpCookie({
      account: finalAccount,
      password: finalPassword,
      rememberme,
    });
    res.json({ code: 0, data });
  } catch (err: any) {
    res.status(500).json({ code: 500, message: err.message || "服务异常" });
  }
});

// 健康检查
app.get("/health", (_, res) => res.json({ ok: true }));

app.listen(config.serverPort, () => {
  console.log(`erp‑token‑service start at port ${config.serverPort}`);
});
