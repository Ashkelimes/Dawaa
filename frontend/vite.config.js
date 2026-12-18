import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// The browser calls /api/... on port 5173; Vite forwards it to the API Gateway (8080)
// and removes the "/api" prefix, so the Gateway sees /auth/login, /drugs, ...
// Same origin for the browser = no CORS setup, and X-Aspect-Trace stays readable.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": {
        target: "http://localhost:8080",
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ""),
      },
    },
  },
});