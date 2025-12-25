import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";
import path from "path";

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue()],
  define: {
    // sockjs-client 및 stompjs 등 구형 라이브러리용 global 폴리필
    global: "window",
  },
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
  },
  server: {
    proxy: {
      "/gmsapi": {
        target: "https://gms.ssafy.io",
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/gmsapi/, "/gmsapi"), // path rewrite is optional if same, but being explicit. Actually GMS probably needs /gmsapi prefix kept.
      },
    },
  },
});
