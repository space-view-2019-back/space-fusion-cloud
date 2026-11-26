import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import { resolve } from "node:path";

export default defineConfig({
  plugins: [react()],
  // 构建产物直接输出到后端 public，便于 Hono 单端口托管
  build: {
    outDir: resolve(__dirname, "../server/public"),
    emptyOutDir: true,
  },
  server: {
    // 监听所有网卡，可用本机 IP（如 10.67.206.150）访问
    host: true,
    port: 5173,
    strictPort: true,
    proxy: {
      "/api": {
        target: "http://127.0.0.1:3001",
        changeOrigin: true,
      },
      "/health": {
        target: "http://127.0.0.1:3001",
        changeOrigin: true,
      },
    },
  },
});
