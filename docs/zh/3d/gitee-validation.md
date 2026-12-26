# Gitee AI 3D 能力验证记录

## 结论

截至 2026-12-26，Gitee AI 可在模型引擎中部署 Transformers、Diffusers 或自定义模型并提供推理 API。Gitee 的 Hunyuan3D-Omni 资源页可用于确认模型与权重信息，但当前没有找到可直接调用的公共 3D 生成任务端点、查询接口和模型文件返回协议。

因此，现有 `GITEE_APIKEY` 单独不足以完成真实 3D 生成验证。当前 `.env` 没有已创建模型引擎的调用 URL 或 ID。本阶段不猜测协议、不把聊天补全 API 当成 3D 服务，也不提交虚构的 Gitee provider。若后续部署自定义模型并取得 endpoint、输入 schema、异步任务查询及产物下载说明，可按其实际协议实现 provider。

## 查阅的官方资料

- [Hunyuan3D-Omni 模型资源](https://ai.gitee.com/hf-models/tencent/Hunyuan3D-Omni)
- [Gitee AI 模型引擎](https://ai.gitee.com/solutions/model-engine)
- [火山 Seed3D 创建任务官方接口](https://docs.volcengine.com/docs/ark/create-3d-generation-task-api?lang=zh)

验证判断基于公开页面与仓库 `.env` 中的配置名称检查。没有把任何凭据写入文档或测试报告。
