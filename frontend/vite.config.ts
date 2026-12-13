import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '.', '');
  return {
    plugins: [react(), tailwindcss()],
    // Same-origin in development, so the SameSite=Strict refresh cookie works.
    server: {
      port: Number(env.DEV_PORT) || 5173,
      proxy: { '/api': env.API_PROXY_TARGET || 'http://localhost:8080' },
    },
    test: {
      environment: 'jsdom',
      setupFiles: ['./src/test/setup.ts'],
      coverage: {
        include: ['src/**/*.{ts,tsx}'],
        // Test helpers and type-only files.
        exclude: ['src/test/**', 'src/shared/types/**', 'src/**/*.d.ts'],
        reporter: ['text', 'html'],
        thresholds: { lines: 85, branches: 85, functions: 85, statements: 85, perFile: true },
      },
    },
  };
});
