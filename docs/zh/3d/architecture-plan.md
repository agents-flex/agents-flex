# agents-flex-3d 能力规划

本文规划在 Agents-Flex 中新增 `agents-flex-3d`，统一接入文生 3D、图生 3D 和 3D 资产后处理服务。内容基于截至 2026-12-26 可查阅的服务商文档，服务能力、配额和模型标识可能继续变化，具体实现前应再次核对官方文档。

## 目标与边界

首期目标是让 Java 使用方以统一请求提交生成任务、查询状态并取得可下载的 3D 资产，同时保留各服务商独有参数。统一层不承担网格渲染、编辑器能力或在本地转换大型模型文件。

建议首期覆盖：

- 文本生成模型（text-to-3D）
- 单图和多视图生成模型（image-to-3D、multi-view-to-3D）
- 贴图开关、PBR、目标格式、种子等常见参数
- 异步提交、状态查询、阻塞等待、失败信息和结果下载
- provider 原始响应与元数据透传

后续阶段可增设模型贴图、格式转换、重拓扑、分割、绑骨动画等操作。这些能力在服务商之间的输入、输出和语义差异较大，首期不建议强行塞进生成请求。

## API 调研摘要

| 服务 | 已公开的能力和接口形态 | 规划建议 |
| --- | --- | --- |
| 阿里云百炼 Tripo | 官方文档提供 Tripo-H3.1、Tripo-P1.0 的文生、单图、多图生成 API，异步创建任务后轮询。任务 ID 有效期 24 小时，输出可包含 GLB/PBR 模型 URL。百炼模型目录还列出贴图、分割、补全、重拓扑、格式转换、绑骨和动画重定向等 Tripo 能力。当前生成文档标注北京地域。 | 建议作为首发 provider。`agents-flex-3d-aliyun` 可以先覆盖生成与查询，后续将后处理能力设计成独立操作接口。不要将 3D 端点套进视频模型类型，尽管当前 URL 路径中包含 `video-generation`。 |
| 火山方舟 Seed3D / 影眸 | 官方 `创建 3D 生成任务` API 提供异步创建和查询。当前文档列出 Doubao Seed3D 图生 3D，另有影眸 `hyper3d-gen2-260112` 支持文生/图生及 GLB、OBJ、STL、FBX、USDZ。任务数据或产物有服务端保留期限，需在响应/文档说明并建议及时下载。 | 建议纳入首发或紧随阿里云。`agents-flex-3d-volcengine` 独立封装火山方舟鉴权、模型 ID 和任务查询。模型能力表需按具体模型区分，不能把一个模型支持的文本输入推广到整个 provider。 |
| Meshy | 官方 API v2 提供 text-to-3D、image-to-3D 等异步任务。生成结果可包含 GLB、OBJ、FBX、STL、USDZ 等格式，具体由端点和 `target_formats` 决定。其文生 3D 任务逐步统一到 `/openapi/v2/tasks/{id}` 查询，结果位于 `output`。Meshy 文档标注 `meshy-7` 作为 3D 生成模型于 2026-12-31 退役，因此适配器不能把它写死为默认模型。 | 作为国际 API 适配器候选。固定调用 `/openapi/v2` 当前任务接口，并将 geometry、texture 模型名称作为配置或请求参数。明确支持用户指定的输出格式。 |
| Tripo 官方 API | 官方 v3 提供文本、图片、多视图生成和任务查询。完成结果包含模型下载地址。具体的端点、文件保留期和账号开通条件应以当前开发者文档为准。 | 如果需要直接接 Tripo 而非通过阿里云百炼，可单独增加 `agents-flex-3d-tripo`。请求/响应结构与百炼 Tripo 不同，不能视作同一个 HTTP 适配器。 |
| 腾讯 HY-3D / TokenHub | HY-3D-3.1/3.0 支持文生、图生、多视图、白模和草图等生成能力。TokenHub 文档提供新一代接入说明，接口采用异步任务，支持 OBJ/GLB 默认文件组和可选单一结果格式。腾讯旧混元生 3D 专项接口文档已标注预下线，且产品能力正在迁移至 TokenHub。 | 面向国内用户的候选。应基于 TokenHub 当前 API Key、路径、任务响应格式单独实现，不复用旧腾讯云专项接口。 |
| Gitee AI 模力方舟 | Gitee AI 上能找到 `tencent/Hunyuan3D-Omni` 模型资源。公开资料也介绍了模型广场 API 和模型引擎，但本次未找到该 3D 模型可直接调用的托管式生成端点、任务查询协议和输出资产合同。模型资源页本身不等于可用的托管推理 API。 | 暂列待验证。确认模型是否已上架可调用 API、模型引擎是否能部署该模型以及实际输入/输出协议后，再判断做 `agents-flex-3d-gitee`，或由用户自建推理服务后接入通用 HTTP provider。 |
| Hyper3D Rodin | 提供商业化 3D 生成服务，是候选供应商。接入前需以当前官方开发者文档验证可申请 API、可用端点、模型格式、商用和区域约束。 | 暂列候选，不纳入 MVP 承诺。 |
| 自托管 Hunyuan3D 等开源模型 | 可在自有 GPU 环境部署推理服务，控制力更强，但要自行承担 GPU、推理并发、模型分发和运维。它不等同于托管 API。 | 作为后续 `agents-flex-3d-selfhosted` provider 方向评估，先测部署成本和许可。 |

### 官方资料

- [Meshy Text to 3D API v2](https://docs.meshy.ai/en/api/v2/text-to-3d)
- [Meshy v2 迁移参考与模型退役信息](https://docs.meshy.ai/en/api/migrate-to-v2/reference)
- [阿里云百炼 Tripo 文生/图生 3D API](https://help.aliyun.com/zh/model-studio/tripo-3d-generation-api-reference)
- [阿里云百炼 Tripo 3D 生成指南](https://help.aliyun.com/zh/model-studio/tripo-3d-generation-guide)
- [火山方舟 3D 生成模型总览](https://docs.volcengine.com/docs/ark/3d-generation?lang=zh)
- [火山方舟创建 3D 生成任务 API](https://docs.volcengine.com/docs/ark/create-3d-generation-task-api?lang=zh)
- [Tripo API 快速开始](https://developers.tripo3d.ai/en/docs/quick-start)
- [Tripo API 功能总览](https://developers.tripo3d.com/en/docs/introduction)
- [Gitee AI Hunyuan3D-Omni 模型资源](https://ai.gitee.com/hf-models/tencent/Hunyuan3D-Omni)
- [Gitee AI 模型引擎](https://ai.gitee.com/solutions/model-engine)
- [腾讯云混元生 3D 产品概述](https://cloud.tencent.com/document/product/1804/120696)
- [腾讯云 TokenHub HY-3D 3.1/3.0 调用指南](https://cloud.tencent.com/document/product/1823/137181)
- [腾讯云旧专项接口调整公告](https://cloud.tencent.com/announce/detail/2403)

## 与 agents-flex-video 的架构对照

当前 `agents-flex-video` 在 `agents-flex-core` 定义统一请求、响应、任务状态和模型接口，聚合模块仅负责 Maven 组织，供应商模块各自依赖 core 并实现协议映射。生成与查询是异步任务的基本路径，`generateAndWait` 则由 core 的基础模型提供通用轮询。

建议沿用相同的分层方式：

```text
agents-flex-core
└── com.agentsflex.core.model.threed
    ├── ThreeDModel
    ├── BaseThreeDModel
    ├── BaseThreeDConfig
    ├── GenerateThreeDRequest
    ├── ThreeDResponse
    ├── ThreeDAsset
    └── ThreeDTaskStatus

agents-flex-3d (聚合 POM)
├── agents-flex-3d-aliyun
├── agents-flex-3d-volcengine
├── agents-flex-3d-meshy
├── agents-flex-3d-tripo
└── agents-flex-3d-tencent-tokenhub
```

`3d` 适合作为 Maven artifactId 的目录名。Java 包建议写为 `model.threed`，类名采用 `ThreeD...`，避免包名以数字开头，也避免把 3D 资产误当成仅含几何网格的 `Mesh`。

## 核心 API 草案

### `GenerateThreeDRequest`

统一常用意图，并允许 `addOption` 透传扩展项：

- `prompt`、`negativePrompt`
- `generationMode`，至少包含 `TEXT_TO_3D`、`IMAGE_TO_3D`、`MULTIVIEW_TO_3D`
- `referenceImage` 与 `referenceImages`，复用 core 的 `Image`
- `targetFormats`，如 `GLB`、`OBJ`、`FBX`、`STL`、`USDZ`
- `texture`、`pbr`、`seed`、`polygonCount` 或 `quality`（仅在语义能跨 provider 对齐时进入公共字段）
- `options` 保存服务商专属配置

输入图片应支持 URL 与已有 `Image` 表示。provider 如果要求先上传文件并取得 token，则由 provider 实现上传过程，不应迫使调用方理解服务商 token。

### `ThreeDModel` 与 `BaseThreeDModel`

接口提供 `generate(GenerateThreeDRequest)`、`getResult(taskId)`、可选的取消能力以及 `generateAndWait(...)`。Base 类负责公共输入校验、任务状态轮询和配置默认等待参数。能力差异由 `BaseThreeDConfig` 的支持值查询或 provider 在提交前给出明确信息，不对 provider 不支持的字段静默丢弃。

取消能力不可假定所有 API 都支持。可通过能力查询或 provider 方法返回“未实现/不支持”，避免虚构远端取消效果。

### `ThreeDAsset`

一个生成任务可能返回多个格式和多张贴图，因此资产结构应表达整个模型包：

- 主模型的 `url`、`format`、`mimeType`、可选 `bytes`
- `thumbnailUrl` 或预览图
- `textureUrls` 或贴图资源列表
- `metadata`，保留面数、尺寸、坐标系、材质等 provider 返回数据
- `writeToFile(...)` 或下载方法

不要把模型只建模成一个 URL 字符串。OBJ 等格式可能依赖 MTL 和贴图文件，未来可以在 `ThreeDAsset` 上增加关联资源集合或打包下载能力。MVP 先完整表达 provider 返回的格式 URL，并清楚说明 URL 的临时有效期。

### `ThreeDResponse` 与状态

统一 `taskId`、`status`、`progress`（可选）、`assets`、错误码/消息、服务商元数据。状态至少包含 `SUBMITTED`、`QUEUED`、`RUNNING`、`SUCCEEDED`、`FAILED`、`CANCELED`、`TIMED_OUT`、`UNKNOWN`。任务的本地等待超时不能表示远端任务已取消。

## Provider 适配结构

每个 provider 模块建议包括：

- `XxxThreeDModelConfig`：API Key、base URL、默认模型、timeout、poll interval、端点覆盖项
- `XxxThreeDModel`：创建任务、查询结果、状态/资产映射
- `XxxThreeDModels`：公开的模型常量或枚举，版本号及时维护
- 单元测试：HTTP 请求路由、图片上传、状态映射、多格式资产映射、未知字段和错误处理
- 集成测试：默认跳过，从环境变量读取密钥，不把密钥写入源码

沿用 `AgentsFlexHttpClient`，除非 provider SDK 确有不可替代的需求。至少测试 200/4xx/5xx、空响应、非法 JSON、任务未完成、任务成功缺少下载地址、服务商 URL 过期等边界。

## 推荐落地阶段

### 阶段一：核心模型契约与阿里云百炼

建立 `agents-flex-core` 中的 3D 类型、`agents-flex-3d` 聚合 POM 和阿里云百炼 Tripo provider。优先支持文生、单图生、多图生、异步查询和资产 URL。先用 GLB 作为跨工具交换的 MVP 默认格式，但让格式可配置且不得默默降级。

### 阶段二：火山方舟与 Meshy

接入火山方舟 Seed3D 图生 3D API，验证任务查询和 ZIP 资产结果。Seed3D 的文本输入只用于 `subdivisionlevel`、`fileformat` 参数命令，本身不提供文生 3D，因此适配器明确拒绝文生请求。随后接入 Meshy v2，覆盖国际 API 与多格式结果。补齐 provider 能力查询。

### 阶段三：腾讯 TokenHub 与 Gitee AI 验证

按 TokenHub HY-3D 当前官方指南实现独立 provider，优先适配国内账号和区域。把旧专项 API 作为预下线接口排除，不因名称相似而复用旧协议。同时验证 Gitee AI Hunyuan3D-Omni 是否有正式托管推理端点，没有的话仅记录自托管适配路径。

### 阶段四：处理型 API 与自托管

根据用户场景再增加纹理、重拓扑、格式转换、分割、绑骨等处理任务。可考虑将“生成”和“处理”抽象成统一 `ThreeDTask` 的不同 operation，前提是实际 API 的任务查询契约可统一。自托管模型单独评估部署适配器。

## 仓库改动清单（实施时）

1. `agents-flex-core` 新增 `model.threed` 包、请求/响应/状态/资产/config/model 基础类型及测试。
2. 根 `pom.xml` 的 `<modules>` 加入 `agents-flex-3d`，dependencyManagement/BOM 加入 provider 依赖。
3. 新建 `agents-flex-3d/pom.xml` 和 provider 模块 POM。
4. 在 `readme_zh.md`、英文 README 和 docs 导航补充模块入口。
5. 增加 `docs/zh/3d/getting-started.md`、provider 接入说明及不带密钥的可运行示例。
6. 运行对应模块单测、整个 reactor 构建和文档示例检查。

## 需要在实现前定下的产品约束

- 首发 provider 是否同时覆盖 Meshy、Tripo 和腾讯 TokenHub。建议公共类型不依赖 provider 数量，首个实现可以先从开发者容易开通和验证的服务开始。
- 资产文件是返回临时 URL，还是默认下载到调用方指定位置。建议 core 默认返回 URL，提供显式落盘 API，不在任务查询时自动下载大文件。
- `ThreeDAsset` 的多文件表示方式。建议最初可容纳一个或多个格式资产，并能挂接贴图/材质资源。
- 坐标轴、单位、纹理、面数等字段只有在 provider 定义接近且语义明确时才做统一参数，其余继续由 `options` 表达。
- 所有模型名和 API 路径都由 config 或 provider 常量管理，避免把会轮换或退役的模型版本硬编码成永久默认值。
