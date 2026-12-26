import { expect, test } from '@playwright/test';
import { readFileSync } from 'node:fs';

const sample = 'Hunyuan3D-2.texture.glb';
const catalog = JSON.parse(readFileSync('dist/models/index.json', 'utf8'));

// 对原始验收文件核对顶点和三角面数。STL 三个顶点描述一个三角面，不共享索引。
const counts = {
    'Hunyuan3D-2.texture.glb': [26084, 40000],
    'Hunyuan3D-2.glb': [45098, 90192],
    'Hi3DGen.glb': [323609, 647214],
    'Hi3DGen.stl': [1941828, 647276],
    'Tencent-HY-3D-3.6.glb': [983766, 1968392],
};

test.beforeEach(async ({ page }) => {
    await page.goto('/');
    await expect(page.locator('#filename')).toHaveText(sample);
    await expect(page.locator('.item')).toHaveCount(catalog.length);
});

/** 取工具栏之间的真实浏览器截图。像素检测能发现只有网格而模型未绘制的情况。 */
async function snapshot(page) {
    const top = await page.locator('.top').boundingBox();
    const bottom = await page.locator('.bottom').boundingBox();
    const y = Math.ceil(top.y + top.height);
    return page.screenshot({ clip: { x: top.x, y, width: top.width, height: bottom.y - y } });
}

/** 检查模型在可见范围内有足够多的亮像素，且与两个工具栏均留有距离。 */
async function expectVisible(page) {
    const pixels = await snapshot(page);
    const result = await page.evaluate(async (data) => {
        const bitmap = await createImageBitmap(await (await fetch('data:image/png;base64,' + data)).blob());
        const { width, height } = bitmap;
        const context = new OffscreenCanvas(width, height).getContext('2d');
        context.drawImage(bitmap, 0, 0);
        const rgba = context.getImageData(0, 0, width, height).data;
        let bright = 0;
        let clipped = 0;
        for (let i = 0; i < width * height; i++) {
            if (rgba[i * 4] <= 100) continue;
            bright++;
            if (i % width < width * 0.9 && (i < width * 2 || i >= width * (height - 2))) clipped++;
        }
        return { fraction: bright / (width * height), clipped };
    }, pixels.toString('base64'));
    expect(result.fraction).toBeGreaterThan(0.015);
    expect(result.clipped).toBe(0);
}

test('逐一渲染真实模型并核对下载内容、顶点及面数', async ({ page }) => {
    const errors = [];
    page.on('pageerror', (error) => errors.push(error.message));
    for (const { name, sample: verified } of catalog) {
        await page.getByTitle(name, { exact: true }).and(page.locator('.item')).click();
        await expect(page.locator('#filename')).toHaveText(name);
        await expect(page.locator('#status')).toBeHidden();
        if (verified) {
            const [vertices, triangles] = counts[name];
            await expect(page.locator('#vertices')).toHaveText(vertices.toLocaleString('zh-CN'));
            await expect(page.locator('#triangles')).toHaveText(triangles.toLocaleString('zh-CN'));
            await expectVisible(page);
        }
        const event = page.waitForEvent('download');
        await page.locator('#download').click();
        const download = await event;
        expect(download.suggestedFilename()).toBe(name);
        expect(readFileSync(await download.path()).equals(readFileSync('public/models/' + name))).toBe(true);
    }
    expect(errors).toEqual([]);
});

test('切换渲染模式、网格和相机后画面会变化，重置可以恢复初始视角', async ({ page }) => {
    const original = await snapshot(page);
    for (const selector of [
        '[data-mode=white]',
        '[data-mode=wire]',
        '[data-mode=material]',
        '#grid',
        '#grid',
        '#more',
        '#less',
    ]) {
        const before = await snapshot(page);
        await page.locator(selector).click();
        expect(before.equals(await snapshot(page)), selector).toBe(false);
    }
    await page.mouse.move(660, 330);
    await page.mouse.down();
    await page.mouse.move(760, 380, { steps: 4 });
    await page.mouse.up();
    expect(original.equals(await snapshot(page))).toBe(false);
    await page.locator('#reset').click();
    expect(original.equals(await snapshot(page))).toBe(true);
    await page.locator('#rotate').click();
    await expect.poll(async () => original.equals(await snapshot(page))).toBe(false);
    await page.locator('#rotate').click();
    await expect(page.locator('#rotate')).toHaveAttribute('aria-pressed', 'false');
    await page.locator('#full').click();
    await expect(page.locator('#stage:fullscreen')).toBeVisible();
    await page.locator('#full').click();
    await expect(page.locator('#stage:fullscreen')).toHaveCount(0);
});

test('导入本地文件，损坏文件不影响已有模型', async ({ page }) => {
    const input = page.locator('#file');
    await input.setInputFiles({
        name: '损坏.glb',
        mimeType: 'model/gltf-binary',
        buffer: Buffer.from('invalid'),
    });
    await expect(page.locator('#status')).toContainText('无法加载');
    await expect(page.locator('#filename')).toHaveText(sample);
    await input.setInputFiles({
        name: '龙首.GLB',
        mimeType: 'model/gltf-binary',
        buffer: readFileSync('sample/' + sample),
    });
    await expect(page.locator('#filename')).toHaveText('龙首.GLB');
    await expect(page.locator('#provider')).toHaveText('本地文件');
    await expect(page.locator('#download')).toHaveAttribute('href', /^blob:/);
    await expectVisible(page);
});

test('手机与横屏均能看到完整模型并访问工具栏', async ({ page }) => {
    for (const [width, height] of [
        [390, 844],
        [320, 568],
        [844, 390],
    ]) {
        await page.setViewportSize({ width, height });
        await expect(page.locator('#open')).toBeInViewport();
        await expect(page.locator('#full')).toBeInViewport();
        await expect(page.locator('.item').first()).toBeInViewport();
        expect(await page.evaluate(() => document.body.scrollWidth)).toBe(width);
        await expectVisible(page);
    }
});

test('下载期间拖入 STL，旧请求不能覆盖新模型', async ({ page }) => {
    let release;
    const pending = new Promise((resolve) => {
        release = resolve;
    });
    await page.route('**/models/' + sample, async (route) => {
        await pending;
        await route.continue();
    });
    const started = page.waitForRequest('**/models/' + sample);
    await page.locator('.item').first().click();
    const request = await started;
    const cancelled = page.waitForEvent('requestfailed', (item) => item === request);
    // 使用内存中的 ASCII STL 触发真实拖放逻辑，此测试不依赖 Maven 生成的本地文件。
    await page.evaluate(() => {
        const dataTransfer = new DataTransfer();
        const triangle = [
            'solid triangle',
            'facet normal 0 0 1',
            'outer loop',
            'vertex 0 0 0',
            'vertex 1 0 0',
            'vertex 0 1 0',
            'endloop',
            'endfacet',
            'endsolid triangle',
        ].join('\n');
        dataTransfer.items.add(new File([triangle], '三角形.stl'));
        window.dispatchEvent(new DragEvent('drop', { dataTransfer }));
    });
    release();
    await cancelled;
    await expect(page.locator('#filename')).toHaveText('三角形.stl');
    await expect(page.locator('#vertices')).toHaveText('3');
    await expect(page.locator('#triangles')).toHaveText('1');
    await expectVisible(page);
});
