import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The frontend calls the API Gateway directly (http://localhost:8080, see src/config.js).
// The gateway allows this origin through its CORS settings.
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true },
  preview: { port: 5173, strictPort: true },
});
