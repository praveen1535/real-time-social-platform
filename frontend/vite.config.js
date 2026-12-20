import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In production the built files go into Spring Boot's static folder, so one
// jar serves both the API and the UI. In dev, /api and /ws are proxied.
export default defineConfig({
  plugins: [react()],
  build: { outDir: '../src/main/resources/static', emptyOutDir: true },
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/ws': { target: 'ws://localhost:8080', ws: true },
    },
  },
});
