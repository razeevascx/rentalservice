export default {
  root: 'frontend',
  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    proxy: {
      '/api': process.env.BACKEND_URL || 'http://127.0.0.1:8080'
    }
  }
};
