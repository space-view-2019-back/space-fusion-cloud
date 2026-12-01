/// <reference types="vite/client" />

declare global {
  interface Window {
    /** 部署根路径，由后端注入 index.html；本地开发为 undefined */
    __ROOT_PATH__?: string;
  }
}

export {};
