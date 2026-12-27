import { defineConfig } from 'vitest/config';

export default defineConfig({
  // The project writes JSX inside .js files (Next.js allows it), so tell esbuild to parse it
  esbuild: { loader: 'jsx', include: /\.jsx?$/, exclude: [], jsx: 'automatic' },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./vitest.setup.js'],
    include: ['__tests__/**/*.test.{js,jsx}'],
  },
});
