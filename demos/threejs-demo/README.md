# Agents-Flex 3D 模型查看器

这是一个独立的 Three.js + Vite 示例。它直接读取 `agents-flex-3d` 的真实生成结果，不需要启动 Java 服务、设置 API Key 或调用生成接口。

## 启动

需要 Node.js 20.19+ 或 22.12+，以及支持 WebGL 2 的浏览器。在仓库根目录执行以下命令。

```sh
cd demos/threejs-demo
npm ci
npm run dev
```

打开终端打印的地址，默认是 <http://localhost:5173/>。首次克隆也能看到随项目提供的龙首雕像。该 GLB 来自 Gitee AI 的 Hunyuan3D-2 图生 3D 任务，包含内嵌纹理。

- 点击缩略图切换模型。按住鼠标左键旋转，滚轮缩放，右键平移。触屏可单指旋转、双指缩放和平移。
- 切换材质、白模和线框，或使用底部工具栏控制视角、自动旋转、网格与全屏。模型信息中的顶点数按文件中的顶点记录统计，STL 的三角面不共享顶点。
- 点击「导入模型」或拖入文件，可在当前页面查看本地 GLB 和 STL。刷新后临时导入的文件会消失。「下载模型」保存原文件，不包含预览时的显示设置。

## 同步真实模型

`npm run dev` 和 `npm run build` 会自动执行 `npm run models`。脚本把仓库下 `agents-flex-3d/target/verified/` 顶层的 GLB、STL 普通文件复制到 `public/models/`，更新同名文件并生成清单。运行中产生新模型时，重新执行 `npm run models` 并刷新页面即可。

| 来源                   | 已验证的文件                                 |
| ---------------------- | -------------------------------------------- |
| Gitee AI · Hunyuan3D-2 | `Hunyuan3D-2.texture.glb`、`Hunyuan3D-2.glb` |
| Gitee AI · Hi3DGen     | `Hi3DGen.glb`、`Hi3DGen.stl`                 |
| 腾讯 TokenHub          | `Tencent-HY-3D-3.6.glb`                      |

仓库只附带带纹理的 GLB 和预览缩略图。同步后的本地副本不进 Git，执行 Maven 清理后仍会保留。其他模型可直接放到 `public/models/` 后重新生成清单。要移除条目，请同时检查源目录和本地副本。脚本按文件内容校验缩略图与来源，其他文件以文件名显示。

查看器支持内嵌资源的普通 GLB 网格和二进制或 ASCII STL。模型需要自带几何体和纹理，不加载外部依赖，也未配置 Draco、KTX2 等额外解码器。STL 沿用本次验收文件的 Y 轴向上约定。

## 构建与测试

```sh
npm run build
npm run preview
npm test
```

使用 HTTP 服务器发布 `dist/` 即可。**构建结果包含同步到本地的所有模型，发布前请检查文件清单。** 浏览器临时导入的文件不会被打包。

`npm test` 先构建，再用 Playwright 启动本机 Google Chrome 验证渲染、文件下载、交互、移动端布局、异常文件和加载中途切换。只有示例文件时也能运行。没有本机 Chrome 时，可使用 Playwright 自带的 Chromium。

```sh
npx playwright install chromium
BROWSER_CHANNEL=chromium npm test
```
