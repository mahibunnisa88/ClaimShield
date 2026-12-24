import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// `npm run build` writes the site into the backend, so Spring Boot serves it at http://localhost:8080
const plainScript = {
  name: 'plain-script',
  enforce: 'post',
  transformIndexHtml: (html) =>
    html.replace(/<script type="module" crossorigin/g, '<script defer').replace(/<link rel="stylesheet" crossorigin/g, '<link rel="stylesheet"'),
}

export default defineConfig({
  base: './',
  plugins: [react(), plainScript],
  server: { proxy: { '/api': 'http://localhost:8080' } },
  build: { outDir: '../backend/src/main/resources/static', emptyOutDir: true, modulePreload: false, assetsInlineLimit: 0, rollupOptions: { output: { format: 'iife' } } },
  experimental: {
    // image paths inside the script must be relative to index.html
    renderBuiltUrl: (file, { hostType }) => (hostType === 'js' ? file : { relative: true }),
  },
})
