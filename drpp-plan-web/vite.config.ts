import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Local dev: /bff calls go to drpp-plan-domain-service on 8081.
    proxy: { '/bff': 'http://localhost:8081' },
  },
});
