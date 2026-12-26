import '@phosphor-icons/web/regular';
import './style.css';
import { parseModel, prepareModel, disposeModel } from './model.js';
import { createViewer } from './viewer.js';

const $ = (selector) => document.querySelector(selector);
const stage = $('#stage');
const library = $('nav');
const download = $('#download');
const fileInput = $('#file');

let viewer;
let loading;
let statusTimer;

/** 状态提示与画布分离，错误发生时保留当前视角，并允许继续选择文件。 */
function notify(message, temporary = false) {
    clearTimeout(statusTimer);
    $('#status').textContent = message;
    $('#status').hidden = !message;
    if (temporary) statusTimer = setTimeout(() => notify(''), 4500);
}

/** 只在文件被选中时才解析大模型。中途切换时取消下载，并回收迟到的解析结果。 */
async function select(entry, button) {
    loading?.abort();
    const controller = new AbortController();
    loading = controller;
    const { signal } = controller;
    notify('正在加载 ' + entry.name);
    let root;
    try {
        const response = await fetch(entry.url, { signal });
        if (!response.ok) throw new Error('模型文件不可用');
        const bytes = await response.arrayBuffer();
        root = await parseModel(entry.name, bytes);
        if (signal.aborted) return;
        const model = prepareModel(root);
        // 文件名会改变手机上工具栏的高度，先更新标题，再计算取景区域。
        $('#filename').textContent = entry.name;
        $('#filename').title = entry.name;
        viewer.show(model);
        root = null; // 此后由查看器负责释放已显示模型。
        library.querySelector('[aria-pressed="true"]')?.setAttribute('aria-pressed', 'false');
        button.setAttribute('aria-pressed', 'true');
        button.scrollIntoView({ block: 'nearest', inline: 'nearest' });
        $('#provider').textContent = entry.provider;
        $('#size').textContent = (bytes.byteLength / 1e6).toFixed(2) + ' MB';
        $('#vertices').textContent = model.vertices.toLocaleString('zh-CN');
        $('#triangles').textContent = model.triangles.toLocaleString('zh-CN');
        download.href = entry.url;
        download.download = entry.name;
        notify('');
    } catch {
        if (!signal.aborted) notify('无法加载 ' + entry.name + '，请检查文件是否完整且包含网格。', true);
    } finally {
        if (root) disposeModel(root);
    }
}

/** 通过模板创建模型条目，文件名一律作为纯文本显示。 */
function appendEntry({ name, sample, file }) {
    const button = $('#item').content.firstElementChild.cloneNode(true);
    const entry = {
        name,
        url: file ? URL.createObjectURL(file) : './models/' + encodeURIComponent(name),
        provider: sample?.provider ?? '本地文件',
    };
    button.title = name;
    button.querySelector('strong').textContent = sample?.title ?? name.slice(0, -4);
    button.querySelector('small').textContent = sample?.description ?? '本地文件';
    button.querySelector('.format').textContent = name.slice(-3).toUpperCase();
    if (sample) {
        const image = new Image();
        image.alt = '';
        image.src = './previews/' + name + '.webp';
        button.querySelector('.thumbnail').replaceChildren(image);
    }
    button.onclick = () => select(entry, button);
    library.append(button);
    $('#count').textContent = library.childElementCount;
    return button;
}

/** 拖入或选择的本地文件使用临时地址，生命周期仅限当前页面，无需上传。 */
function importFiles(files) {
    const buttons = Array.from(files)
        .filter((file) => /\.(glb|stl)$/i.test(file.name))
        .map((file) => appendEntry({ name: file.name, file }));
    if (buttons.length) buttons[0].click();
    else notify('支持导入 GLB 或 STL 文件', true);
}

/** 绑定文件入口、渲染模式和相机工具。 */
function bindControls() {
    $('#open').onclick = () => fileInput.click();
    fileInput.onchange = () => {
        importFiles(fileInput.files);
        fileInput.value = '';
    };
    window.ondragover = (event) => {
        event.preventDefault();
        $('#drop').hidden = false;
    };
    window.ondragleave = (event) => {
        if (!event.relatedTarget) $('#drop').hidden = true;
    };
    window.ondrop = (event) => {
        event.preventDefault();
        $('#drop').hidden = true;
        importFiles(event.dataTransfer.files);
    };

    const modes = document.querySelectorAll('[data-mode]');
    for (const button of modes) {
        button.onclick = () => {
            modes.forEach((item) => item.setAttribute('aria-pressed', item === button));
            viewer.setMode(button.dataset.mode);
        };
    }
    $('#reset').onclick = viewer.reset;
    $('#more').onclick = () => viewer.zoom(0.8);
    $('#less').onclick = () => viewer.zoom(1.25);
    $('#grid').onclick = () => viewer.setGrid(toggle($('#grid')));
    $('#rotate').onclick = () => {
        const active = toggle($('#rotate'));
        $('#rotate i').className = active ? 'ph ph-pause' : 'ph ph-play';
        viewer.setRotation(active);
    };
    if (!document.fullscreenEnabled) $('#full').hidden = true;
    $('#full').onclick = async () => {
        try {
            if (document.fullscreenElement) await document.exitFullscreen();
            else await stage.requestFullscreen();
        } catch {
            notify('浏览器未允许全屏显示', true);
        }
    };
    document.onfullscreenchange = () => {
        const full = Boolean(document.fullscreenElement);
        $('#full i').className = full ? 'ph ph-arrows-in' : 'ph ph-arrows-out';
        $('#full').title = full ? '退出全屏' : '全屏';
        $('#full').setAttribute('aria-label', $('#full').title);
    };
}

/** 同步按钮的视觉状态与读屏器可识别的开关状态。 */
function toggle(button) {
    const value = button.getAttribute('aria-pressed') !== 'true';
    button.setAttribute('aria-pressed', value);
    return value;
}

/** 先创建 WebGL 上下文，再读取清单。清单不可用时仍支持手动导入。 */
async function start() {
    try {
        viewer = createViewer($('#viewport'), $('#axes'));
    } catch {
        notify('无法启动 WebGL 2，请在浏览器中启用硬件加速后刷新。');
        return;
    }
    bindControls();
    try {
        const response = await fetch('./models/index.json', { cache: 'no-store' });
        const catalog = await response.json();
        catalog.forEach(appendEntry);
        if (!loading) library.firstElementChild?.click();
    } catch {
        notify('未找到模型清单，可直接拖入 GLB 或 STL 文件。', true);
    }
}
start();
