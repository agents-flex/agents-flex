import { defineConfig } from '@playwright/test';

export default defineConfig({
    testDir: 'tests',
    workers: 1,
    timeout: 60000,
    use: {
        baseURL: 'http://127.0.0.1:4178',
        channel: process.env.BROWSER_CHANNEL || 'chrome',
        launchOptions: { args: ['--enable-unsafe-swiftshader'] },
        viewport: { width: 1100, height: 720 },
        screenshot: 'only-on-failure',
    },
    webServer: {
        command: 'npm run preview -- --host 127.0.0.1 --port 4178 --strictPort',
        url: 'http://127.0.0.1:4178',
    },
});
