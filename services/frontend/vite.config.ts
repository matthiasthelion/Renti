import { fileURLToPath, URL } from 'node:url'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Khi chạy `npm run dev`, mọi request /api được chuyển tới API Gateway (cổng 8080)
// nên frontend không gặp lỗi CORS ở môi trường dev.
export default defineConfig({
  plugins: [react()],
  // Dùng chung một file deploy/.env cho cả dự án. Chỉ biến có tiền tố VITE_ mới được đưa vào code
  // chạy trên trình duyệt; mật khẩu DB, khóa JWT... trong cùng file không bao giờ lọt vào bundle.
  envDir: fileURLToPath(new URL('../../deploy', import.meta.url)),
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  build: {
    // Tách thư viện ra các file riêng: trình duyệt cache được, chỉ tải lại code của dự án khi deploy
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            { name: 'vendor-react', test: /node_modules[\\/](react|react-dom|react-router|scheduler)[\\/]/ },
            { name: 'vendor-antd', test: /node_modules[\\/](antd|@ant-design|@rc-component|rc-[^\\/]+)[\\/]/ },
            { name: 'vendor-map', test: /node_modules[\\/](leaflet|react-leaflet|@react-leaflet)[\\/]/ },
          ],
        },
      },
    },
    chunkSizeWarningLimit: 1200, // Ant Design tự nó đã khoảng 1 MB trước khi nén
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
})
