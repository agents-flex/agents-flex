import { defineConfig } from 'vite';

export default defineConfig({
    // 静态构建也可以部署到站点的子目录。
    base: './',
    server: { fs: { allow: ['.'] } },
});
