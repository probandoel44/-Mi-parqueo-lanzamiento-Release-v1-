import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  base: "/",
  plugins: [react()],
  server: {
    host: "localhost",
    proxy: {
      "/api": "http://localhost:8081",
      "/view/eventos": {
        target: "http://localhost:8081",
        changeOrigin: true
      },
      "/view": "http://localhost:8081"
    }
  },
  build: {
    outDir: "dist",
    emptyOutDir: true
  }
});
