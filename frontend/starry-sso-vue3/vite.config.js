import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import process from 'node:process'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')

  console.log('VITE_APP_API_AUTH_SERVER_PATH: ' + env.VITE_APP_API_AUTH_SERVER_PATH)

  return {
    plugins: [vue(), vueDevTools()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      host: '127.0.0.1',
      port: 7080,
      proxy: {
        // 配置跨域代理，当访问http://[localhost:port]/api/auth时，将会转发到https://[import.meta.env.VITE_APP_API_AUTH_SERVER_PATH]的根路径
        '/api/auth': {
          target: env.VITE_APP_API_AUTH_SERVER_PATH,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/api\/auth/, ''),
        },
      },
    },
  }
})
