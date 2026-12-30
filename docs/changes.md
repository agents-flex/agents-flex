# Agents-Flex ChangeLog

## v2.3.6 20261230
- fix(core): keep every tool call of a streamed delta
- fix(skills): do not ignore explicit single-file search targets
- fix(skills): match search-root files for leading `**/` glob patterns
- fix(skills): preserve OpenSandbox stat errors for non-missing files
- feat(websearch): add Olostep search provider
- fix(skills): mark matched lines accurately in grep context output
- feat(video): add Loopling video provider
- fix(rerank): avoid mutating input and handle partial rerank results
- fix(skills): resolve relative search root in SkillRuntimeSearchTools
- docs(3d): add resource generation guide, provider navigation and Three.js quick start
- docs(async-task): document 3D generation, routing, recovery and live verification
- test(demos): verify persistent 3D generation against live providers
- test(async-task): restore multiview 3D jobs and assets from JDBC after restart
- test(async-task): verify 3D routing, cancellation and retry without resubmission
- test(async-task): cover 3D media validation, state transitions and query failures
- feat(async-task): adapt 3D generation and polling to persistent workers
- fix(skill): correct expiration messages for published file links
- fix(skill): prevent integer overflow when calculating the read end line
- fix(skill): preserve exit status and error messages when truncating shell output
- feat(demos): preview generated GLB and STL models in a Three.js viewer
- fix(video): keep polling a task when a status query returns 429 or 5xx
- feat(3d): add Tripo v3 adapter for text, image and multiview generation
- feat(gitee-3d): add Idol Gaussian splatting model support
- feat(3d): add Gitee AI Moark adapter for Hunyuan3D-2 and Hi3DGen
- fix(core): do not complete tool arguments cut at the output limit
- fix(3d): preserve TokenHub job IDs during polling and verify generated GLB files
- style(3d): reformat Java code with 4-space indentation and Javadoc
- docs: format and annotate 3D model code
- fix(3d): map TokenHub multiview input correctly
- fix(3d): align Tencent adapter with current task schema
- feat(3d): add Tencent TokenHub adapter
- feat(3d): add Meshy v2 adapter
- feat(3d): add Volcengine Seed3D adapter
- feat(3d): add core and Aliyun Tripo adapter
- fix(core): report error events that arrive inside a stream
- fix(chroma): compute the score from the distance type of the collection
- fix(skill): capture configured runtime when building skill tools
- fix(skill): anchor edit snippets to the actual replacement position
- feat(audio): add Telnyx speech-to-text and text-to-speech module
- fix(doc-extractor): keep HTML content whose class only contains "ad", "adv" or "hot"
- fix(core): decode escapes in single-quoted tool argument strings
- feat(websearch): add SearchApi search provider
- feat(websearch): TinyFish error hints, code-point query limit, domain normalising
- feat(websearch): add TinyFish search provider
- fix(core): keep the outer object when tool arguments miss the closing brace
- docs(mcp): add zero-auth Streamable HTTP public example
- fix(core): do not split surrogate pairs in SimpleDocumentSplitter
- docs(changes): add horizontal rule separators between changelog sections
- fix(skills): prevent early termination and index errors when grep receives only an offset

---
- fix(core): 保留流式增量消息中的所有工具调用。
- fix(skills): 显式指定单个文件作为搜索目标时，不再忽略该文件。
- fix(skills): 让以 `**/` 开头的 glob 模式也能匹配搜索根目录下的文件。
- fix(skills): 保留 OpenSandbox 的 stat 操作中除文件不存在以外的错误。
- feat(websearch): 新增 Olostep 搜索服务。
- fix(skills): 在 grep 的上下文输出中准确标记匹配行。
- feat(video): 新增 Loopling 视频生成服务。
- fix(rerank): 避免修改重排序输入，并处理仅返回部分结果的情况。
- fix(skills): 在 SkillRuntimeSearchTools 中正确解析相对路径指定的搜索根目录。
- docs(3d): 新增 3D 资源生成指南、服务商导航和 Three.js 快速入门。
- docs(async-task): 补充 3D 生成、任务路由、恢复和真实服务验证文档。
- test(demos): 使用真实服务验证持久化 3D 生成任务。
- test(async-task): 验证重启后能通过 JDBC 恢复多视图 3D 任务及其资源。
- test(async-task): 验证 3D 任务路由、取消和重试行为，确保不会重复提交任务。
- test(async-task): 覆盖 3D 媒体校验、状态转换和查询失败场景。
- feat(async-task): 让持久化任务执行器支持 3D 生成和轮询。
- fix(skill): 修正已发布文件链接的有效期提示。
- fix(skill): 防止计算读取结束行号时发生整数溢出。
- fix(skill): 截断 Shell 输出时保留退出状态和错误信息。
- feat(demos): 使用 Three.js 查看器预览生成的 GLB 和 STL 模型。
- fix(video): 查询任务状态返回 429 或 5xx 时继续轮询。
- feat(3d): 新增 Tripo v3 适配器，支持通过文本、单张图片和多视图生成 3D 模型。
- feat(gitee-3d): 增加对 Idol 高斯泼溅模型的支持。
- feat(3d): 新增 Gitee AI Moark 适配器，支持 Hunyuan3D-2 和 Hi3DGen。
- fix(core): 工具参数因达到输出上限而被截断时，不再自动补全。
- fix(3d): 轮询时保留 TokenHub 任务 ID，并校验生成的 GLB 文件。
- style(3d): 统一 Java 代码的四空格缩进和 Javadoc 格式。
- docs: 整理 3D 模型代码格式并补充注释。
- fix(3d): 修正 TokenHub 多视图输入的映射。
- fix(3d): 将腾讯适配器调整为当前的任务数据结构。
- feat(3d): 新增腾讯 TokenHub 适配器。
- feat(3d): 新增 Meshy v2 适配器。
- feat(3d): 新增火山引擎 Seed3D 适配器。
- feat(3d): 新增 3D 核心功能和阿里云 Tripo 适配器。
- fix(core): 上报流式响应中收到的错误事件。
- fix(chroma): 根据集合的距离度量类型计算得分。
- fix(skill): 构建技能工具时保留已配置的运行时实例。
- fix(skill): 根据实际替换位置定位编辑结果中的代码片段。
- feat(audio): 新增 Telnyx 语音转文字和文字转语音模块。
- fix(doc-extractor): 保留 CSS 类名中仅含有 “ad”、“adv” 或 “hot” 子串的 HTML 内容。
- fix(core): 解析单引号工具参数字符串中的转义字符。
- feat(websearch): 新增 SearchApi 搜索服务。
- feat(websearch): 完善 TinyFish 错误提示，按 Unicode 码点限制查询长度并规范化域名。
- feat(websearch): 新增 TinyFish 搜索服务。
- fix(core): 工具参数缺少右花括号时保留最外层对象。
- docs(mcp): 新增无需认证的公共 Streamable HTTP 服务示例。
- fix(core): 避免 SimpleDocumentSplitter 拆分 Unicode 代理对。
- docs(changes): 在更新日志的英文和中文列表之间添加水平分隔线。
- fix(skills): 修复 grep 仅传入 offset 时提前结束遍历并抛出下标越界异常的问题。


## v2.3.5 20261221
- feat(audio): add speech diarization metadata support
- refactor(audio): migrate Volcengine STT to realtime protocol
- feat(audio): add structured speech recognition segments
- feat(audio): define streaming recognition event state
- feat(audio): map provider STT segments to typed responses
- docs(audio): document typed STT response fields
- test(audio): verify streaming STT response contract
- docs(audio): add Javadoc comments to speech-to-text models

---
- feat(audio): 增加语音说话人分离元数据支持。
- refactor(audio): 将火山引擎语音转文字迁移到实时协议。
- feat(audio): 增加结构化语音识别片段。
- feat(audio): 定义流式识别事件状态。
- feat(audio): 将各提供方的语音识别片段映射为类型化响应。
- docs(audio): 补充类型化语音识别响应字段的文档。
- test(audio): 验证流式语音识别响应契约。
- docs(audio): 为语音转文字模型添加 Javadoc 注释。


## v2.3.4 20261217
- chore: update vector database packaging dependencies
- docs(readme): simplify Traditional Chinese language label
- feat(audio): add streaming speech-to-text support for Aliyun, Tencent and Volcano Engine
- feat(websearch): add Webz.io News Search provider
- docs: add Traditional Chinese (Taiwan) README
- fix(core): avoid duplicate OkHttp classes from the OTLP sender
- fix(mcp): surface text error details and structuredContent in McpTool#invoke
- fix(websearch): count Context query code points
- feat(websearch): add Context.dev search provider

---
- chore: 更新向量数据库的打包依赖。
- docs(readme): 简化 README 中的繁体中文语言标签。
- feat(audio): 为阿里云、腾讯云和火山引擎添加流式语音转文字支持。
- feat(websearch): 新增 Webz.io 新闻搜索提供方。
- docs: 新增繁体中文（台湾）版 README。
- fix(core): 避免 OTLP 发送器引入重复的 OkHttp 类。
- fix(mcp): 在 McpTool#invoke 中返回文本错误详情和 structuredContent。
- fix(websearch): 修正 Context 查询的码点计数。
- feat(websearch): 新增 Context.dev 搜索提供方。


## v2.3.3 20261210
- feat(chat): support the MiniMax M4 thinking protocol
- feat(image): add MiniMax H3 text-to-image generation
- feat(store): support adding and deleting sets in vector databases
- feat(store): support deleting vector database collections
- feat(websearch): set User-Agent on Tapline search requests
- feat(websearch): add Tapline search provider
- fix(jdbc-store): support Oracle time query syntax
- fix(thinking): allow safe fallback for disabled thinking with none protocol
- feat(websearch): add Keenable search provider
- feat(doc-extractor): set default to Markdown with HTML tables
- refactor(extractor): simplify to TextBlock model
- refactor(extractor): use structured block model
- refactor(extractor): migrate extractors to structured document model
- chore(core): exclude conflicting transitive dependencies
- feat(websearch): add SpecStream search provider
- fix(mcp): read JSON Schema type unions and non-string enums
- fix(skill): escape front matter values before building the XML summary
- fix(core): stop infinite recursion in Condition.toString and value rendering
- feat(websearch): add Outcrawl search provider
- fix(query): reject null comparison values instead of matching nothing
- chore(skills): optimize temporary file expiration
- fix(skill): match the front matter delimiter as a line, not a substring
- fix(text2sql): detect the row cap by keyword instead of substring
- fix(text2sql): insert the tenant filter into the WHERE clause
- feat(skills): add Predicate-based skill filter for directory loading
- fix(websearch): fail when the search API replies with an HTTP error
- feat(websearch): add SerpBase search provider
- docs(agent): add context token usage documentation
- feat(compression): add usage-based compression and limit recovery
- fix(document): avoid redundant overlapping tail chunks

---
- feat(chat): 支持 MiniMax M4 思考协议。
- feat(image): 新增 MiniMax H3 文本生成图像功能。
- feat(store): 支持在向量数据库中添加和删除集合。
- feat(store): 支持删除向量数据库集合。
- feat(websearch): 为 Tapline 搜索请求设置 User-Agent。
- feat(websearch): 新增 Tapline 搜索提供方。
- fix(jdbc-store): 支持 Oracle 的时间查询语法。
- fix(thinking): 在使用 none 协议且关闭思考功能时，允许安全回退。
- feat(websearch): 新增 Keenable 搜索提供方。
- feat(doc-extractor): 将 Markdown（含 HTML 表格）设为默认文档提取格式。
- refactor(extractor): 简化为 TextBlock 模型。
- refactor(extractor): 改用结构化块模型。
- refactor(extractor): 将提取器迁移到结构化文档模型。
- chore(core): 排除存在冲突的传递依赖。
- feat(websearch): 新增 SpecStream 搜索提供方。
- fix(mcp): 支持读取 JSON Schema 类型联合和非字符串枚举值。
- fix(skill): 在生成 XML 摘要前转义 front matter 字段值。
- fix(core): 修复 Condition.toString 和值渲染中的无限递归。
- feat(websearch): 新增 Outcrawl 搜索提供方。
- fix(query): 拒绝空值比较条件，避免查询静默匹配不到结果。
- chore(skills): 优化技能临时文件的过期清理。
- fix(skill): 将 front matter 分隔符按整行匹配，而非按子字符串匹配。
- fix(text2sql): 按关键字而非子字符串检测行数上限。
- fix(text2sql): 将租户过滤条件插入 WHERE 子句。
- feat(skills): 为目录加载新增基于 Predicate 的技能过滤器。
- fix(websearch): 搜索 API 返回 HTTP 错误时改为抛出失败。
- feat(websearch): 新增 SerpBase 搜索提供方。
- docs(agent): 新增上下文 Token 用量文档。
- feat(compression): 新增基于用量的上下文压缩和超限恢复功能。
- fix(document): 避免文档尾部生成重复的重叠分块。


## v2.3.2 20261028
- docs(observability): add Grafana tutorial and enhance cache probe demo
- feat(ocr): add structured document model to OCR response and providers
- docs(observability): add Grafana tutorial and enhance cache probe demo
- refactor(observability): align metric names with OTel GenAI conventions
- feat(cache): add prompt cache token tracking and observability
- test(somark): add integration test for synchronous OCR recognition
- feat(ocr): add SoMark document parsing adapter
- feat(http-client): support collections in multipart form data
- feat(demo): add DeepSeek + OTel observability demo
- style(observability): reformat javadoc comments to multi-line format
- feat(websearch): add Serply search provider serply
- test: add OpenTelemetryAgentEventListener span/metric tests
- feat: implement OpenTelemetry AgentEventListener
- chore: add agents-flex-observability-otel module skeleton
- fix(agent): window context before model middleware so maxAttachedMessages only trims between turns
- fix(agent): preserve whitespace-only tokens in streaming deltas
- feat: add optional you.com search integration
- feat(doc-extractor): support file:// URLs in extractFromUrl method
- refactor(chat): extract thinking protocol into pluggable handler
- fix(websearch): throw SearchException on Brave HTTP errors instead of silently returning an empty result
- fix(websearch): throw SearchException on Tavily HTTP errors instead of silently returning an empty result

---
- docs(observability): 新增 Grafana 教程并完善缓存探针演示。
- feat(ocr): 为 OCR 响应和提供方增加结构化文档模型。
- docs(observability): 新增 Grafana 教程并完善缓存探针演示。
- refactor(observability): 按照 OTel GenAI 规范统一指标名称。
- feat(cache): 增加提示缓存 Token 跟踪和可观测性。
- test(somark): 为同步 OCR 识别添加集成测试。
- feat(ocr): 新增 SoMark 文档解析适配器。
- feat(http-client): 支持 multipart 表单数据中的集合类型。
- feat(demo): 新增 DeepSeek 与 OTel 可观测性演示。
- style(observability): 将可观测性相关 Javadoc 注释统一调整为多行格式。
- feat(websearch): 新增 Serply 搜索提供方。
- test: 为 OpenTelemetryAgentEventListener 添加 Span 和指标测试。
- feat: 实现 OpenTelemetry AgentEventListener。
- chore: 添加 agents-flex-observability-otel 模块骨架。
- fix(agent): 在模型中间件运行前裁剪上下文，使 maxAttachedMessages 仅在轮次之间截断消息。
- fix(agent): 保留流式增量中仅包含空白字符的 Token。
- feat: 新增可选的 You.com 搜索集成。
- feat(doc-extractor): 支持 extractFromUrl 方法处理 file:// URL。
- refactor(chat): 将思考协议提取为可插拔的处理器。
- fix(websearch): Brave 返回 HTTP 错误时抛出 SearchException，而不是静默返回空结果。
- fix(websearch): Tavily 返回 HTTP 错误时抛出 SearchException，而不是静默返回空结果。


## v2.3.1 20261015
- docs(graph): update knowledge graph tools documentation
- style(graph-tools): format code according to team style guide
- refactor(jdbc): remove legacy lease column migration logic from schema initialization
- feat(graph): add knowledge graph tools module for agent integration
- docs(graph): update documentation for entity resolution and error handling
- docs(menu): update navigation links and remove unused documentation pages
- feat(graph): add JDBC graph store implementation
- docs(graph): update knowledge extraction quality documentation
- refactor(graph): refactor ingestion components with improved naming and interfaces
- refactor(extractor): migrate entity resolution and registry components
- refactor(graph): remove incremental graph ingestion components
- docs(graph): refactor knowledge extraction documentation structure
- fix: Delete fields that do not need to be created
- fix(document-extraction): fix filename sanitization and HTML title conversion
- feat: Gitee interface returns error code for docking
- docs: fix stale @param result in MarkdownTableSplitter javadoc
- docs(graph): restructure knowledge extraction documentation
- docs(graph): update documentation for Graph SDK architecture and concepts
- fix(nebula): reject GROUP BY in MATCH syntax for Nebula 3.8 compatibility
- test(graph): add comprehensive integration tests for Neo4j graph operations
- feat(query): extend graph query with string operations and advanced filtering
- feat(graph): enhance query filtering and ingestion reliability
- feat(graph): add plan fingerprint verification and state machine validation
- feat(graph): add operation persistence and fact provenance tracking
- fix(graph): refine incremental ingestion logic and document state handling
- feat(graph): add operation idempotency and audit trail support
- feat(graph): add incremental graph ingestion service with document state management
- feat(graph): add knowledge graph extraction module with document processing pipeline
- feat(nebula): enhance NebulaGraph integration with schema management and query compilation
- fix(nebula): resolve VID handling and space management issues
- test(graph): add comprehensive test coverage for graph API contracts
- test(graph): add comprehensive test coverage for graph import lifecycle and query contracts
- feat(graph): enhance graph capabilities and import service with structured limits and streaming support
- docs: clarify MCP header placeholder behavior
- feat(graph): add graph database module with Neo4j and Nebula support

---
- docs(graph): 更新知识图谱工具文档。
- style(graph-tools): 按照团队代码规范格式化图谱工具代码。
- refactor(jdbc): 从 Schema 初始化逻辑中移除旧版租约列迁移处理。
- feat(graph): 新增供 Agent 集成使用的知识图谱工具模块。
- docs(graph): 更新实体消歧和错误处理文档。
- docs(menu): 更新导航链接并移除未使用的文档页面。
- feat(graph): 新增基于 JDBC 的图存储实现。
- docs(graph): 更新知识抽取质量相关文档。
- refactor(graph): 重构图数据导入组件，改进命名和接口设计。
- refactor(extractor): 迁移实体消歧和注册表组件。
- refactor(graph): 移除增量图数据导入组件。
- docs(graph): 重构知识抽取文档结构。
- fix: 修复不应创建的字段仍被创建的问题。
- fix(document-extraction): 修复文件名清理和 HTML 标题转换。
- feat: 使 Gitee 接口在对接时返回错误码。
- docs: 修正 MarkdownTableSplitter Javadoc 中过时的 @param result 描述。
- docs(graph): 重组知识抽取文档。
- docs(graph): 更新 Graph SDK 架构与概念文档。
- fix(nebula): 为兼容 Nebula 3.8，在 MATCH 语法中拒绝 GROUP BY。
- test(graph): 为 Neo4j 图操作添加全面的集成测试。
- feat(query): 扩展图查询的字符串操作和高级筛选能力。
- feat(graph): 增强图查询筛选和数据导入的可靠性。
- feat(graph): 新增执行计划指纹校验和状态机验证。
- feat(graph): 新增操作持久化和事实来源追踪。
- fix(graph): 完善增量导入逻辑和文档状态处理。
- feat(graph): 新增操作幂等性和审计追踪支持。
- feat(graph): 新增支持文档状态管理的增量图数据导入服务。
- feat(graph): 新增包含文档处理流水线的知识图谱抽取模块。
- feat(nebula): 增强 NebulaGraph 集成，支持 Schema 管理和查询编译。
- fix(nebula): 修复 VID 处理和图空间管理问题。
- test(graph): 为图 API 契约添加全面的测试覆盖。
- test(graph): 为图导入生命周期和查询契约添加全面的测试覆盖。
- feat(graph): 增强图能力和导入服务，增加结构化限制与流式处理支持。
- docs: 说明 MCP 请求头占位符的行为。
- feat(graph): 新增图数据库模块，支持 Neo4j 和 Nebula。


## v2.3.0 20260916
- docs(store): clarify persistent storage and explicit task execution semantics
- test(jdbc): add real MySQL integration tests with required flag support
- refactor(agent): remove worker lease mechanism and simplify task execution
- fix(core): match Markdown header code fence delimiters
- feat(tool): add AgentToolCancellation for managing external resource cleanup
- refactor(agent): improve execution registry thread safety and stop handling
- feat(agent): add stop and stopAndWait methods for immediate execution interruption
- feat(agent): enhance agent event system and user interaction handling
- refactor(agent): extract tool call processing logic to dedicated processor
- refactor(agent): separate approval exception from general suspension base class
- feat(agent): enhance tool approval system with multi-stage support
- feat(toolsearch): add semantic tool search provider
- feat(wiki): enhance XML/Markdown serialization and security
- fix(router): prevent duplicate error notifications in streaming chat model
- docs(agent): update agent documentation with detailed configuration and loading guides
- (docs): remove task planning and subagent navigation items

---
- docs(store): 说明持久化存储和显式任务执行的语义。
- test(jdbc): 新增真实 MySQL 集成测试，并支持通过 required 标志控制是否执行。
- refactor(agent): 移除 Worker 租约机制并简化任务执行。
- fix(core): 修复 Markdown 标题代码围栏分隔符的匹配。
- feat(tool): 新增 AgentToolCancellation，用于管理外部资源清理。
- refactor(agent): 改进执行注册表的线程安全性和停止处理。
- feat(agent): 新增 stop 和 stopAndWait 方法，以便立即中断执行。
- feat(agent): 增强 Agent 事件系统和用户交互处理。
- refactor(agent): 将工具调用处理逻辑提取到专用处理器中。
- refactor(agent): 将审批异常从通用挂起基类中分离。
- feat(agent): 增强工具审批系统，支持多阶段审批。
- feat(toolsearch): 新增语义工具搜索提供方。
- feat(wiki): 增强 Wiki 的 XML/Markdown 序列化和安全性。
- fix(router): 避免流式聊天模型重复发送错误通知。
- docs(agent): 更新 Agent 文档，补充详细配置和加载指南。
- (docs): 移除任务规划和子 Agent 导航项。


## v2.2.9 20260903
- fix(agent): propagate chat context into timed tool execution
- feat(agent): enhance tool execution with chat context propagation
- docs(agent): add demo documentation for agent showcase
- refactor(agent): migrate suspension protocol fields to typed properties
- feat(tool): add retry information to agent tool context
- feat(compression): add compression start callback and refine event system
- refactor(compression): replace compression condition with decider interface
- refactor(agent): remove event data sanitization framework
- refactor(agent): replace retry classifier with retry decider
- feat(compression): enhance context compression with validation and size limits
- feat(compression): add compression failure strategy and improve context management
- fix(chat): ensure immutable chat options through copy operations
- test(validation): enhance test coverage for edge cases and error conditions
- feat(agent): add context compression timeout and parallel tool call controls
- refactor(agent): optimize compression cache clearing and tool visibility filtering
- feat(agent): enhance context compression and execution policies with advanced timeout and parallel execution features
- feat(compression): add configurable context compression options
- feat(agent): replace AgentTurnPhase with AgentTurnExecutionPoint for external tool execution
- feat(tools): add execution tracking and resume context for tool calls
- refactor(agent): remove child gagent and planning module in the agent
- refactor(compression): replace coordinator with processor for context compression
- refactor(agent): move exception classes to dedicated package
- refactor(compression): replace compression trigger with condition interface
- refactor(compression): replace compression policy trigger signature with input object
- refactor(compression): simplify context compression coordinator and policy implementation
- refactor(agent): move compression classes to separate package
- feat(agent): add context compression events and integrate with agent runner
- refactor(agent): consolidate context compression configuration into unified policy
- docs(java): add comprehensive javadoc documentation for agent components
- refactor(memory): remove default methods from ChatMemory interface
- fix(core): strip markdown code fences from tool call arguments

---
- fix(agent): 将聊天上下文传递到定时工具执行中。
- feat(agent): 增强工具执行时的聊天上下文传递。
- docs(agent): 新增 Agent 演示项目的使用文档。
- refactor(agent): 将挂起协议字段迁移为类型化属性。
- feat(tool): 在 Agent 工具上下文中加入重试信息。
- feat(compression): 为上下文压缩增加开始回调并完善事件系统。
- refactor(compression): 用决策器接口替换上下文压缩条件。
- refactor(agent): 移除事件数据清理框架。
- refactor(agent): 用重试决策器替换重试分类器。
- feat(compression): 为上下文压缩增加校验和大小限制。
- feat(compression): 新增压缩失败处理策略并改进上下文管理。
- fix(chat): 确保复制操作生成的聊天选项不可变。
- test(validation): 补充边界情况和错误条件的测试覆盖。
- feat(agent): 增加上下文压缩超时和并行工具调用控制。
- refactor(agent): 优化压缩缓存清理和工具可见性筛选。
- feat(agent): 为上下文压缩和执行策略增加高级超时及并行执行能力。
- feat(compression): 增加可配置的上下文压缩选项。
- feat(agent): 将 AgentTurnPhase 替换为 AgentTurnExecutionPoint，以支持外部工具执行。
- feat(tools): 为工具调用增加执行跟踪和恢复上下文。
- refactor(agent): 移除 Agent 中的子 gagent 和规划模块。
- refactor(compression): 用处理器替换上下文压缩协调器。
- refactor(agent): 将异常类移至专用包。
- refactor(compression): 用条件接口替换上下文压缩触发器。
- refactor(compression): 将压缩策略触发方法的参数改为输入对象。
- refactor(compression): 简化上下文压缩协调器和策略实现。
- refactor(agent): 将压缩相关类移至独立包。
- feat(agent): 新增上下文压缩事件，并将其接入 Agent 运行器。
- refactor(agent): 将上下文压缩配置整合到统一策略中。
- docs(java): 为 Agent 组件补充完整的 Javadoc 文档。
- refactor(memory): 移除 ChatMemory 接口中的默认方法。
- fix(core): 去除工具调用参数外围的 Markdown 代码围栏。


## v2.2.8 20260817
- refactor(memory): remove default methods from ChatMemory interface
- refactor(doc-extractor): replace deprecated ImageUtils with ImageUtil
- refactor(documents): replace ExtractedImageHandler with DocumentImagePublisher
- style(javadoc): standardize javadoc comment formatting across all classes
- docs(util): add documentation for AgentsFlexHttpClient and JsonSanitizer
- feat(http): add gzip response decoding support to http client
- feat(document): add HTML img tag support to image describer
- test(ocr): update integration tests with extended timeout and raw artifact saving
- docs(ocr): update MinerU OCR documentation with authentication methods and adapter features
- test(mineru): add comprehensive PDF OCR integration tests and improve credential handling
- feat(ocr): add OpenXLab authentication support for MinerU OCR
- docs(ocr): Update image processing instructions for Baidu OCR and introductory documents
- feat(ocr): Enhanced OCR Markdown parser supports HTML image processing and bytecode MIME type detection
- docs(ocr): Update image processing related document instructions
- test(gitee-ocr): Add PDF recognition integration testing to verify the complete link
- feat(ocr): Support remote image download and OCR analysis enhancement function
- refactor(document): Refactoring document splitter implementation and improving boundary handling
- fix: fix and close https://github.com/agents-flex/agents-flex/issues/62
- docs(async-task): update getting started guide with comprehensive overview
- docs(ocr): update documentation for markdown result handling and image processing
- feat(document): add DocumentImageDescriber for generating image descriptions
- feat(ocr): add OCR markdown resolution with image handling support
- refactor(doc): move ExtractedImageHandler interface to core module
- docs(nav): add store benchmark comparison documentation
- feat(document): add MarkdownTableSplitter for splitting long tables
- test(benchmark): add JDBC and Redis store benchmark tests
- fix(store): prevent reclamation of cancelled terminal turns and handle expired submissions
- feat(async-task-store): enhance Redis async task store with submission lease handling
- fix(store): prevent canceled terminal turns from re-entering runnable queue
- docs(async-task): enhance worker lifecycle documentation
- feat(async-task): allow canceled and expired tasks to bypass admission control
- feat(asynctask): enhance handler selection and type resolution
- feat(asynctask): add parameter validation and handler selection for persistent async tasks
- docs(website): update documentation with async task best practices and OCR features
- docs(sidebar): add OCR and async task documentation sections
- feat(core): add async task framework with OCR and video model support
- feat(ocr): add comprehensive OCR model abstraction and Baidu implementation
- style(docs): add nowrap style and update comparison table formatting
- style(docs): update documentation theme and logo styling
- feat(docs): add logo support for dark mode theme
- actor(docsref): update VitePress theme configuration and styling

---
- refactor(memory): 移除 ChatMemory 接口中的默认方法。
- refactor(doc-extractor): 用 ImageUtil 替换已弃用的 ImageUtils。
- refactor(documents): 用 DocumentImagePublisher 替换 ExtractedImageHandler。
- style(javadoc): 统一所有类中 Javadoc 注释的格式。
- docs(util): 新增 AgentsFlexHttpClient 和 JsonSanitizer 的文档。
- feat(http): 为 HTTP 客户端增加 GZIP 响应解码支持。
- feat(document): 使图像描述器支持 HTML img 标签。
- test(ocr): 更新 OCR 集成测试，延长超时时间并保存原始产物。
- docs(ocr): 更新 MinerU OCR 文档，介绍认证方式和适配器功能。
- test(mineru): 新增完整的 PDF OCR 集成测试并改进凭据处理。
- feat(ocr): 为 MinerU OCR 增加 OpenXLab 认证支持。
- docs(ocr): 更新百度 OCR 图像处理说明和入门文档。
- feat(ocr): 增强 OCR Markdown 解析器，支持处理 HTML 图片并检测字节流的 MIME 类型。
- docs(ocr): 更新图像处理相关文档说明。
- test(gitee-ocr): 新增 PDF 识别集成测试，用于验证 Gitee OCR 完整调用链。
- feat(ocr): 支持下载远程图片并增强 OCR 分析功能。
- refactor(document): 重构文档分割器实现并改进边界处理。
- fix: 修复并关闭 https://github.com/agents-flex/agents-flex/issues/62。
- docs(async-task): 更新异步任务入门指南，补充完整概述。
- docs(ocr): 更新 Markdown 结果处理和图像处理相关文档。
- feat(document): 新增 DocumentImageDescriber，用于生成图像描述。
- feat(ocr): 新增支持图像处理的 OCR Markdown 解析功能。
- refactor(doc): 将 ExtractedImageHandler 接口移至 core 模块。
- docs(nav): 新增存储组件基准测试对比文档。
- feat(document): 新增 MarkdownTableSplitter，用于拆分过长的表格。
- test(benchmark): 新增 JDBC 和 Redis 存储组件的基准测试。
- fix(store): 避免回收已取消的终态轮次，并处理过期提交。
- feat(async-task-store): 为 Redis 异步任务存储增加提交租约处理。
- fix(store): 避免已取消的终态轮次重新进入可运行队列。
- docs(async-task): 完善 Worker 生命周期文档。
- feat(async-task): 允许已取消和已过期的任务跳过准入控制。
- feat(asynctask): 增强异步任务处理器选择和类型解析。
- feat(asynctask): 为持久化异步任务增加参数校验和处理器选择功能。
- docs(website): 更新网站文档，介绍异步任务最佳实践和 OCR 功能。
- docs(sidebar): 在侧边栏中新增 OCR 和异步任务文档栏目。
- feat(core): 新增支持 OCR 和视频模型的异步任务框架。
- feat(ocr): 新增完整的 OCR 模型抽象和百度实现。
- style(docs): 为文档添加 nowrap 样式并更新对比表格格式。
- style(docs): 更新文档主题和 Logo 样式。
- feat(docs): 为深色模式增加 Logo 支持。
- actor(docsref): 更新 VitePress 主题配置和样式。


## v2.2.7 20260810
- docs(website): add document extractors documentation and enable MPA mode
- docs: remove en documentation files and samples
- docs(community): update communication and contribution guidelines
- style(docs): refine homepage layout and content structure
- refactor(docs): update theme layout and styling for enhanced accessibility
- docs(menu): rename Tool to Function Call in navigation and links
- docs(sidebar): refactor documentation structure and remove cursor enhancement
- refactor(doc-extractor): move document extraction components to dedicated module
- feat(agent): add conditional tool group and context compression support
- feat(store): add context compression state persistence with JDBC and Redis support
- feat(agent): add context compression coordinator for incremental history management
- refactor(agent): remove compactBeforeContextCompression option
- feat(agent): add option to normalize tool turns before semantic compression
- refactor(model-router): update ChatModelSelector interface to use ChatModelCandidates
- feat(model-router): add custom selector support for RoutedChatModel
- feat(agent): add multimodal chat model support
- feat(compression): add per-message context compression strategy
- feat(agent): add incremental context compression feature
- feat(agent): add semantic summarization with chat model
- feat(agent): enhance context compression with system message support and local strategies
- feat(agent): add semantic context compression and recent turn protection
- feat(agent): add context window management with turn-based limits
- fix(router): enhance circuit breaker and retry mechanism with endpoint deduplication
- feat(embedding): add RoutedEmbeddingModel with load balancing and circuit breaking
- feat(model-router): enhance RoutedChatModel with streaming fault tolerance
- feat(chat): enhance RoutedChatModel with robust streaming and retry mechanisms
- feat(model): add structured model error classification and retry handling
- docs(agent): add execution policy and tool context documentation
- refactor(agent): move tool error message factory from agent to execution policy
- feat(agent): add ToolErrorMessageFactory for customizing tool error messages
- feat(chat): enable ToolGroup to provide chat interceptors dynamically
- refactor(core): move tool group classes to dedicated package Michael
- refactor(chat): move streaming state from ChatOptions to ChatContext
- refactor(util): rename isEmpty method to isMetadataEmpty in Metadata class
- feat(chat): implement request-level ChatOptions copying for thread safety
- refactor(chat): enhance ChatInterceptorProvider with registration support
- feat(chat): add ChatInterceptorProvider support for dynamic request-level interceptors
- refactor(toolsearch): remove prompt binding and simplify tool search logic
- feat(agent): add dynamic tool resolution support via middleware
- feat(agent): add cancellation reason configuration for agent execution policy
- feat(agent): add configurable interrupted message templates for agent execution
- refactor(store): remove default methods from AgentTurnStore interface
- refactor(agent): rename requestCancellation to cancel method
- feat(chat): add Agent module and add file support and provider tools to OpenAI chat configuration
- feat(chat): Add comprehensive test coverage for all new configuration options

---
- docs(website): 新增文档提取器文档并启用 MPA 模式。
- docs: 移除英文文档文件和示例。
- docs(community): 更新社区沟通和贡献指南。
- style(docs): 首页布局和内容结构优化。
- refactor(docs): 调整主题布局和样式以提升无障碍体验。
- docs(menu): 在导航和链接中将 Tool 更名为 Function Call。
- docs(sidebar): 重构文档结构并移除光标特效。
- refactor(doc-extractor): 将文档提取组件移至专用模块。
- feat(agent): 为 Agent 增加条件工具组和上下文压缩支持。
- feat(store): 支持通过 JDBC 和 Redis 持久化上下文压缩状态。
- feat(agent): 新增上下文压缩协调器，用于增量管理对话历史。
- refactor(agent): 移除 compactBeforeContextCompression 选项。
- feat(agent): 新增选项，可在语义压缩前规范化工具调用轮次。
- refactor(model-router): 更新 ChatModelSelector 接口，改用 ChatModelCandidates。
- feat(model-router): 为 RoutedChatModel 增加自定义选择器支持。
- feat(agent): 为 Agent 增加多模态聊天模型支持。
- feat(compression): 新增按消息执行的上下文压缩策略。
- feat(agent): 新增增量上下文压缩功能。
- feat(agent): 使用聊天模型新增语义摘要功能。
- feat(agent): 增强上下文压缩，支持系统消息和本地策略。
- feat(agent): 新增语义上下文压缩并保护最近的对话轮次。
- feat(agent): 新增基于对话轮次限制的上下文窗口管理。
- fix(router): 通过端点去重改进路由熔断器和重试机制。
- feat(embedding): 新增支持负载均衡和熔断的 RoutedEmbeddingModel。
- feat(model-router): 为 RoutedChatModel 增强流式容错能力。
- feat(chat): 为 RoutedChatModel 增强可靠的流式处理和重试机制。
- feat(model): 新增结构化模型错误分类和重试处理。
- docs(agent): 新增执行策略和工具上下文文档。
- refactor(agent): 将工具错误消息工厂从 Agent 移至执行策略。
- feat(agent): 新增 ToolErrorMessageFactory，用于自定义工具错误消息。
- feat(chat): 允许 ToolGroup 动态提供聊天拦截器。
- refactor(core): 将工具组相关类移至专用包 Michael。
- refactor(chat): 将流式状态从 ChatOptions 移至 ChatContext。
- refactor(util): 将 Metadata 类中的 isEmpty 方法重命名为 isMetadataEmpty。
- feat(chat): 实现请求级别的 ChatOptions 复制，以保证线程安全。
- refactor(chat): 增强 ChatInterceptorProvider，支持注册拦截器。
- feat(chat): 新增 ChatInterceptorProvider，以动态提供请求级拦截器。
- refactor(toolsearch): 移除提示词绑定并简化工具搜索逻辑。
- feat(agent): 通过中间件为 Agent 增加动态工具解析支持。
- feat(agent): 为 Agent 执行策略增加取消原因配置。
- feat(agent): 为 Agent 执行增加可配置的中断消息模板。
- refactor(store): 移除 AgentTurnStore 接口中的默认方法。
- refactor(agent): 将 requestCancellation 方法重命名为 cancel。
- feat(chat): 新增 Agent 模块，并为 OpenAI 聊天配置增加文件支持和提供方工具。
- feat(chat): 为所有新增配置选项补充全面的测试覆盖。


## v2.2.6 20260731
- refactor(doc-extractor): move document extraction from core into an independent Maven module
- refactor(doc-extractor): rename File2Text APIs to DocumentExtractionService, DocumentExtractor, and DocumentExtractors
- test(doc-extractor): migrate format tests and add public API and lifecycle coverage
- docs(doc-extractor): update module documentation, navigation, and migration guidance
- chore(deps): update fastjson2 dependency to version 2.0.63
- feat(message): enhance JSON sanitization for unquoted string values in tool calls
- feat(video): enhance video configuration with generation mode support and validation
- feat(image): add model-specific capability validation framework
- feat(image): add OpenAI and Gemini image model adapters
- refactor(image): enhance image configuration with additional properties and validation
- refactor(image): standardize JavaDoc comments across image adapter implementations
- feat(openai): add OpenAI image generation model adapter

---
- refactor(doc-extractor): 将文档提取功能从 core 移至独立的 Maven 模块。
- refactor(doc-extractor): 将 File2Text API 重命名为 DocumentExtractionService、DocumentExtractor 和 DocumentExtractors。
- test(doc-extractor): 迁移格式测试，并增加公共 API 和生命周期测试覆盖。
- docs(doc-extractor): 更新模块文档、导航和迁移指南。
- chore(deps): 将 fastjson2 依赖升级至 2.0.63。
- feat(message): 增强工具调用中未加引号字符串值的 JSON 清理处理。
- feat(video): 增强视频配置，支持生成模式并增加校验。
- feat(image): 新增针对不同模型能力的校验框架。
- feat(image): 新增 OpenAI 和 Gemini 图像模型适配器。
- refactor(image): 扩展图像配置属性并增强校验。
- refactor(image): 统一图像适配器实现中的 Javadoc 注释格式。
- feat(openai): 新增 OpenAI 图像生成模型适配器。


## v2.2.5 20260727
- fix: Fix session directory conversion failure issue in Windows environment
- docs(toolsearch): add comprehensive documentation and improve code comments for tool search functionality
- refactor(core): rename StreamResponseListener methods for clarity
- removes(qcloud): remove QCloud vector store support
- feat(skills): implement lazy skill preparation and caching
- docs(skills): update documentation links for skill runtime workspace
- docs(chat): update Chinese documentation for core chat components
- docs(skills): update documentation for artifact store and file publishing
- feat(store): add ClickHouse vector store implementation
- feat(store): add Infinity vector database support
- docs(skills): add comprehensive documentation for skill configuration and workspace management
- feat(store): add Apache Cassandra as vector storage option
- feat(store): add Weaviate vector database integration
- feat(store): add MongoDB Atlas vector store implementation
- docs(chat): add ToolSearchTool documentation and navigation entry
- feat(toolsearch): add progressive tool discovery with in-memory search provider
- feat(store): add OpenSearch condition expression support
- test(store): add document store search functionality tests
- feat(store): enhance OpenSearch vector store with filtering and connection management
- feat(store): add null checks and improve search wrapper functionality
- feat(store): add MariaDB vector store support
- remove(vectorex): remove VectoRex and VectoRexDB store modules
- refactor(aliyun): migrate DashVector store to official Java SDK
- docs(store): add comprehensive vector store module documentation
- docs(store): add comprehensive javadoc documentation for store components
- feat(store): add SQL-like condition expression parsing support
- refactor(qdrant): replace expression adaptor with native condition builder
- refactor(store): rename PgvectorConditionBuilder to PgvectorExpressionAdaptor and update vector handling
- feat(chroma): add Chroma vector store implementation with condition building support
- feat(store): add PgvectorConditionBuilder and enhance PgvectorVectorStore functionality
- feat(store): add getter method for child condition in Group class
- test(elasticsearch): add integration tests for ElasticSearchVectorStore
- feat(elasticsearch): enhance vector store with expression filtering and connection management
- fix(store): correct NIN operator and enhance Milvus expression handling
- feat(redis): enhance RedisVectorStore with concurrent safety and metadata support
- docs(skills): update file publishing documentation and tool descriptions
- feat(demo): add console interactive demo and improve skills demo

---
- fix: 修复 Windows 环境下会话目录转换失败的问题。
- docs(toolsearch): 为工具搜索功能补充完整文档并改进代码注释。
- refactor(core): 重命名 StreamResponseListener 方法，使其含义更清晰。
- removes(qcloud): 移除 QCloud 向量存储支持。
- feat(skills): 实现技能的延迟准备和缓存。
- docs(skills): 更新技能运行时工作区相关文档链接。
- docs(chat): 更新核心聊天组件的中文文档。
- docs(skills): 更新制品存储和文件发布文档。
- feat(store): 新增 ClickHouse 向量存储实现。
- feat(store): 增加对 Infinity 向量数据库的支持。
- docs(skills): 新增技能配置和工作区管理的完整文档。
- feat(store): 新增 Apache Cassandra 向量存储选项。
- feat(store): 新增 Weaviate 向量数据库集成。
- feat(store): 新增 MongoDB Atlas 向量存储实现。
- docs(chat): 新增 ToolSearchTool 文档和导航入口。
- feat(toolsearch): 新增渐进式工具发现功能及内存搜索提供方。
- feat(store): 增加 OpenSearch 条件表达式支持。
- test(store): 新增文档存储搜索功能测试。
- feat(store): 增强 OpenSearch 向量存储的筛选和连接管理能力。
- feat(store): 增加空值检查并改进搜索包装器功能。
- feat(store): 增加 MariaDB 向量存储支持。
- remove(vectorex): 移除 VectoRex 和 VectoRexDB 存储模块。
- refactor(aliyun): 将 DashVector 存储迁移到官方 Java SDK。
- docs(store): 新增完整的向量存储模块文档。
- docs(store): 为存储组件补充完整的 Javadoc 文档。
- feat(store): 新增类 SQL 条件表达式解析支持。
- refactor(qdrant): 用原生条件构造器替换 Qdrant 表达式适配器。
- refactor(store): 将 PgvectorConditionBuilder 重命名为 PgvectorExpressionAdaptor，并更新向量处理逻辑。
- feat(chroma): 新增支持条件构造的 Chroma 向量存储实现。
- feat(store): 新增 PgvectorConditionBuilder 并增强 PgvectorVectorStore 功能。
- feat(store): 为 Group 类增加获取子条件的方法。
- test(elasticsearch): 为 ElasticSearchVectorStore 添加集成测试。
- feat(elasticsearch): 增强 Elasticsearch 向量存储的表达式筛选和连接管理能力。
- fix(store): 修正 NIN 运算符并增强 Milvus 表达式处理。
- feat(redis): 增强 RedisVectorStore 的并发安全性和元数据支持。
- docs(skills): 更新文件发布文档和工具描述。
- feat(demo): 新增控制台交互式演示并改进技能演示。


## v2.2.4 20260724
- docs(sidebar): add sandbox conversation isolation lab to documentation
- test(sandbox): add integration tests for AIO and Open Sandbox skill runtimes
- test(openai): add DeepSeek API integration test
- docs(skills): update documentation and tool names
- refactor(runtime): move conversation store implementations to dedicated package
- feat(runtime): add conversation workspace isolation for skill runtimes
- docs(chat): add comprehensive GlobalChatInterceptors documentation
- feat(tool): add description field to ToolGroup with getter and builder method
- docs(chat): update documentation for chat interceptor and tool group
- style(chat): format JavaDoc comments and improve code documentation
- refactor(chat): rename buildRequest to buildRequestSpec in ChatRequestSpecBuilder
- feat(message): enhance AiMessage with detailed documentation and content management
- refactor(chat): implement ordered interceptor registration system
- refactor(chat): replace ToolGroupMatchContext with ChatContext and enhance interceptor chain
- feat(chat): add conditional tool group support for dynamic tool attachment
- feat(message): enhance AiMessage with OpenAI response metadata support
- refactor(skills): update license headers and enhance local skill runtime
- feat(runtime): add directory listing capability to skill runtime filesystem
- feat(observability): migrate to canonical OpenTelemetry GenAI semantic conventions
- feat(observability): add unified correlation attributes for bot and turn tracking
- docs(observability): add comprehensive observability documentation with concepts and scenarios
- docs(observability): add comprehensive javadoc and comments for telemetry components
- feat(observability): add runtime-based telemetry routing and contextual span enrichment
- feat(observability): add JDBC persistence exporter for OpenTelemetry data
- refactor(observability): enhance observability infrastructure with improved interceptor management
- feat(open-sandbox): add network policy configuration support
- docs(menu): restructure skills documentation with dedicated module
- feat(runtime): add connection config builder support to OpenSandbox runtime
- test(aliyun-oss): add integration tests for Aliyun OSS skill artifact store
- feat(skills): add AWS S3 and S3-compatible artifact store support

---
- docs(sidebar): 在文档中新增沙箱会话隔离实验指南。
- test(sandbox): 为 AIO 和 Open Sandbox 技能运行时添加集成测试。
- test(openai): 新增 DeepSeek API 集成测试。
- docs(skills): 更新技能文档和工具名称。
- refactor(runtime): 将会话存储实现移至专用包。
- feat(runtime): 为技能运行时增加会话工作区隔离。
- docs(chat): 新增 GlobalChatInterceptors 完整文档。
- feat(tool): 为 ToolGroup 增加 description 字段及其 getter 和构建器方法。
- docs(chat): 更新聊天拦截器和工具组文档。
- style(chat): 整理 JavaDoc 注释格式并改进代码文档。
- refactor(chat): 将 ChatRequestSpecBuilder 中的 buildRequest 重命名为 buildRequestSpec。
- feat(message): 完善 AiMessage 文档并增强内容管理能力。
- refactor(chat): 实现有序的拦截器注册机制。
- refactor(chat): 用 ChatContext 替换 ToolGroupMatchContext 并增强拦截器链。
- feat(chat): 增加条件工具组支持，以便动态附加工具。
- feat(message): 增强 AiMessage，使其支持 OpenAI 响应元数据。
- refactor(skills): 更新技能模块的许可证头并增强本地技能运行时。
- feat(runtime): 为技能运行时文件系统增加目录列表能力。
- feat(observability): 迁移到标准的 OpenTelemetry GenAI 语义约定。
- feat(observability): 为 Bot 和对话轮次跟踪增加统一的关联属性。
- docs(observability): 新增完整的可观测性文档，介绍概念和使用场景。
- docs(observability): 为遥测组件补充完整的 Javadoc 和注释。
- feat(observability): 新增基于运行时的遥测路由和上下文 Span 丰富功能。
- feat(observability): 新增基于 JDBC 的 OpenTelemetry 数据持久化导出器。
- refactor(observability): 改进拦截器管理，增强可观测性基础设施。
- feat(open-sandbox): 增加 OpenSandbox 网络策略配置支持。
- docs(menu): 调整文档菜单，为技能文档设置独立模块。
- feat(runtime): 为 OpenSandbox 运行时增加连接配置构建器支持。
- test(aliyun-oss): 为阿里云 OSS 技能制品存储增加集成测试。
- feat(skills): 新增 AWS S3 及兼容 S3 的制品存储支持。


## v2.2.3 20260720
- feat(skills): add artifact storage support for multiple cloud providers
- refactor(tool): replace tool-commons with specialized tool modules
- feat(skills): add artifact store support for skill management
- style(home): update homepage hero section styling and content
- refactor(file2text): consolidate markdown formatting for tables and images across extractors
- feat(skills): add selective skill loading by name from directory
- refactor(skill): move file publishing classes from attachment to file package
- docs(guides): update Chinese documentation with comprehensive guides
- fix(skills): correct string comparison and add missing sandbox option
- feat(theme): implement interactive cursor effects and redesign hero section
- feat(file2text): add custom image handler support for document extractors
- feat(skills): add sandbox runtimes and enhance skill discovery

---
- feat(skills): 新增多个云服务提供方的技能制品存储支持。
- refactor(tool): 用专用工具模块替换 tool-commons。
- feat(skills): 为技能管理增加制品存储支持。
- style(home): 首页首屏区域的样式和内容更新。
- refactor(file2text): 统一各提取器输出的 Markdown 表格和图片格式。
- feat(skills): 新增按名称从目录中选择性加载技能的功能。
- refactor(skill): 将文件发布类从 attachment 包移至 file 包。
- docs(guides): 更新中文文档并补充完整指南。
- fix(skills): 修正字符串比较并补上缺失的沙箱选项。
- feat(theme): 实现交互式光标效果并重新设计首屏区域。
- feat(file2text): 为文档提取器增加自定义图片处理器支持。
- feat(skills): 新增沙箱运行时并增强技能发现能力。


## v2.2.2 20260716
- docs(rag): update File2Text documentation with comprehensive guide Michael
- feat(file2text): integrate Apache Tika for enhanced document parsing support
- feat(file2text): enhance document extraction capabilities
- refactor(http): use default http client instance across all model implementations
- refactor(http): replace HttpClient with AgentsFlexHttpClient for enhanced observability
- docs(image): remove OpenAI compatible services link from getting started
- test(image): add volcengine homepage assets generation test
- refactor(image): remove deprecated refImages methods and enhance documentation
- docs(image): add comprehensive documentation for image model components
- test(image): add integration tests for aliyun gitee and volcengine image models
- feat(websearch): add Firecrawl Search provider
- docs(image): remove deprecated image service documentation and update supported services
- refactor(image): replace Bailian with Aliyun image provider and enhance core image functionality
- docs(image): add comprehensive image module documentation with multiple provider guides
- feat(docs): add multimodal capabilities showcase with image video and audio examples
- feat(video): add Gitee AI video generation support
- feat: Introducing mathematical calculation tools into intelligent data analysis
- feat(video): add video model support for agents-flex
- feat(video): add comprehensive video generation model support
- refactor(demos): update ChatConfig to BaseChatConfig in demo classes
- refactor(core): Rename ChatConfig class to BaseChatConfig and replace ChatConfig with BaseChatConfig in core components
- feat(image): add reference image support and update Volcengine integration
- docs(audio): update volcengine module name reference
- rename(agents): rename volc module to volcengine
- test(agents): add comprehensive test coverage for core utilities and tool scanning
- refactor(skills): use try-with-resources for file input stream management
- refactor(core): improve retry mechanism with nanosecond precision timing
- fix(json): replace Long.getLong with Long.parseLong for string conversion
- fix(image): handle URL query parameters and fragments in MIME type detection
- refactor(tool): enhance tool scanning with duplicate prevention and proxy handling
- refactor(file2text): optimize BOM detection and stream handling in encoding utility
- docs(tools): update chart config tool parameter description

---
- docs(rag): 更新 File2Text 文档，补充完整指南 Michael。
- feat(file2text): 集成 Apache Tika 以增强文档解析支持。
- feat(file2text): 增强文档提取能力。
- refactor(http): 在所有模型实现中使用默认 HTTP 客户端实例。
- refactor(http): 用 AgentsFlexHttpClient 替换 HttpClient，以增强可观测性。
- docs(image): 从入门指南中移除 OpenAI 兼容服务链接。
- test(image): 新增火山引擎首页素材生成测试。
- refactor(image): 移除已弃用的 refImages 方法并完善文档。
- docs(image): 新增图像模型组件的完整文档。
- test(image): 为阿里云、Gitee 和火山引擎图像模型增加集成测试。
- feat(websearch): 新增 Firecrawl 搜索提供方。
- docs(image): 移除已弃用的图像服务文档并更新支持的服务列表。
- refactor(image): 用阿里云图像提供方替换百炼，并增强图像核心功能。
- docs(image): 新增图像模块完整文档，涵盖多个提供方的使用指南。
- feat(docs): 新增多模态能力展示，包含图像、视频和音频示例。
- feat(video): 增加 Gitee AI 视频生成支持。
- feat: 为智能数据分析引入数学计算工具。
- feat(video): 为 Agents-Flex 增加视频模型支持。
- feat(video): 增加完整的视频生成模型支持。
- refactor(demos): 在演示类中将 ChatConfig 更新为 BaseChatConfig。
- refactor(core): 将 ChatConfig 类重命名为 BaseChatConfig，并在 core 组件中完成替换。
- feat(image): 增加参考图支持并更新火山引擎集成。
- docs(audio): 更新音频文档中的火山引擎模块名称引用。
- rename(agents): 将 volc 模块重命名为 volcengine。
- test(agents): 为核心工具类和工具扫描增加全面的测试覆盖。
- refactor(skills): 使用 try-with-resources 管理文件输入流。
- refactor(core): 通过纳秒级计时改进重试机制。
- fix(json): 将字符串转换中的 Long.getLong 替换为 Long.parseLong。
- fix(image): 在 MIME 类型检测时处理 URL 查询参数和片段。
- refactor(tool): 增强工具扫描，避免重复注册并处理代理对象。
- refactor(file2text): 优化编码工具中的 BOM 检测和流处理。
- docs(tools): 更新图表配置工具的参数说明。


## v2.2.0 20260713
- feat(websearch): add Firecrawl Search provider
- refactor(config): handle url-based transport type fallback in McpConfig
- refactor(mcp): update schema parsing to use Map instead of JsonSchema object
- refactor(client): update HTTP transport customization and schema handling
- chore(build): update mcp version from 1.1.3 to 2.0.0
- feat(toolcall): enhance JSON parsing with JavaScript expression support
- docs(getting-started): update agents-flex-bom version to 2.1.9
- fix(core): prevent BigInteger overflow when converting BigDecima
- feat(message): add file URL support to user messages and chat configuration
- feat(openai): add media type support configuration for chat message serialization
- fix(chat): correct boolean logic for media support checks
- feat: add Tavily provider to websearch developer docs
- feat: add Tavily as commented-out option in websearch demo
- feat: add TavilySearchProvider to websearch module
- style(docs): adjust responsive design and visual elements
- docs(readme): update readme content structure
- feat(docs): redesign homepage with custom theme and visual elements
- docs(readme): update banners and add language toggle links
- docs(readme): update documentation with comprehensive framework overview
- feat: add LiteLLM as AI gateway provider
- feat(util): add comprehensive string validation utilities and tests

---
- feat(websearch): 新增 Firecrawl 搜索提供方。
- refactor(config): 在 McpConfig 中处理基于 URL 的传输类型回退。
- refactor(mcp): 更新 Schema 解析逻辑，改用 Map 而非 JsonSchema 对象。
- refactor(client): 更新 HTTP 传输定制和 Schema 处理方式。
- chore(build): 将 MCP 版本从 1.1.3 升级到 2.0.0。
- feat(toolcall): 增强 JSON 解析，支持 JavaScript 表达式。
- docs(getting-started): 将入门文档中的 agents-flex-bom 版本更新为 2.1.9。
- fix(core): 修复 BigDecimal 转换时 BigInteger 溢出的问题。
- feat(message): 为用户消息和聊天配置增加文件 URL 支持。
- feat(openai): 为聊天消息序列化增加媒体类型支持配置。
- fix(chat): 修正媒体支持检查中的布尔逻辑。
- feat: 在网页搜索开发文档中加入 Tavily 提供方。
- feat: 在网页搜索演示中加入注释掉的 Tavily 选项。
- feat: 在网页搜索模块中新增 TavilySearchProvider。
- style(docs): 调整文档的响应式布局和视觉元素。
- docs(readme): 更新 README 内容结构。
- feat(docs): 使用自定义主题和视觉元素重新设计首页。
- docs(readme): 更新横幅并添加语言切换链接。
- docs(readme): 更新文档，补充完整的框架概览。
- feat: 新增 LiteLLM 作为 AI 网关提供方。
- feat(util): 新增完整的字符串校验工具及对应测试。


## v2.1.9 20260625
- docs(audio): add documentation for audio streaming and recording features
- test(openai): update OpenAI chat model test with context attributes and debug logging
- fix(chat): resolve chat context management in streaming operations
- docs(menu): add audio module section with tts/stt documentation
- feat(bom): add audio model dependencies to flex bom
- chore(license): add copyright headers to audio module files
- fix(audio): ensure client cleanup in Volc streaming TTS model
- test(volc): add file output functionality to audio streaming tests
- feat(audio): add configurable resource ID and URL support for Volc TTS
- fix(audio): throw exception when directory creation fails in TTS response
- test(audio): add comprehensive tests for Volc audio services
- feat(audio): add VolcEngine audio streaming protocol implementation
- feat(util): add multiple key-value pair creation methods to Maps utility class
- feat(audio): add getVoiceOrDefault method to TextToSpeechOptions
- feat(audio): add file output capability to text-to-speech response
- feat(audio): add audio format detection and enhance STT/TTS functionality
- test(aliyun): add comprehensive audio functionality tests
- feat(audio): add aliyun speech services with configurable endpoints
- feat(audio): add Tencent audio services integration
- feat(audio): add Aliyun audio services integration
- feat(audio): add speech-to-text and text-to-speech model interfaces and implementations
- feat(message): add logging for JSON parsing errors in ToolCall
- refactor(chat): remove default temperature value in ChatOptions
- docs: fix duplicate words in PDF forms guide

---
- docs(audio): 新增音频流式处理与录音功能文档。
- test(openai): 更新 OpenAI 聊天模型测试，加入上下文属性和调试日志。
- fix(chat): 修复流式操作中的聊天上下文管理。
- docs(menu): 在文档菜单中新增音频模块及 TTS/STT 文档栏目。
- feat(bom): 将音频模型依赖加入 Flex BOM。
- chore(license): 为音频模块文件添加版权声明。
- fix(audio): 确保火山引擎流式 TTS 模型会清理客户端资源。
- test(volc): 为音频流式测试增加文件输出功能。
- feat(audio): 为火山引擎 TTS 增加可配置的资源 ID 和 URL。
- fix(audio): TTS 响应目录创建失败时抛出异常。
- test(audio): 为火山引擎音频服务补充全面测试。
- feat(audio): 实现火山引擎音频流式协议。
- feat(util): 为 Maps 工具类增加多组键值对创建方法。
- feat(audio): 在 TextToSpeechOptions 中增加 getVoiceOrDefault 方法。
- feat(audio): 为文本转语音响应增加文件输出能力。
- feat(audio): 增加音频格式检测并增强 STT/TTS 功能。
- test(aliyun): 为阿里云音频功能补充全面测试。
- feat(audio): 新增支持可配置端点的阿里云语音服务。
- feat(audio): 集成腾讯云音频服务。
- feat(audio): 集成阿里云音频服务。
- feat(audio): 新增语音转文字与文字转语音模型接口及实现。
- feat(message): 为 ToolCall 中的 JSON 解析错误添加日志。
- refactor(chat): 移除 ChatOptions 中默认的 temperature 值。
- docs: 修正文档中 PDF 表单指南的重复用词。


## v2.1.8 20260611
- docs(chat): add WebFetch tool documentation and navigation entry
- chore: Optimize AI recognition to call intelligent agent name logic
- docs(subagent): update agent selection instructions and error messaging
- chore(deps): update dependency versions in pom files
- feat(chat): add toString methods to chat configuration classes
- feat(tools): add toString implementations for tool classes
- refactor(demos): rename Main class to SubagentDemo
- fix(subagent): correct XML formatting and improve agent tool descriptions
- fix(core): restore polymorphic Message deserialization in ReActAgentState.fromJSON

---
- docs(chat): 新增 WebFetch 工具文档及导航入口。
- chore: 优化 AI 识别并调用智能 Agent 名称的逻辑。
- docs(subagent): 更新子 Agent 选择说明和错误提示。
- chore(deps): 更新 POM 文件中的依赖版本。
- feat(chat): 为聊天配置类增加 toString 方法。
- feat(tools): 为工具类增加 toString 实现。
- refactor(demos): 将 Main 类重命名为 SubagentDemo。
- fix(subagent): 修正子 Agent 的 XML 格式并改进 Agent 工具描述。
- fix(core): 恢复 ReActAgentState.fromJSON 中 Message 的多态反序列化。


## v2.1.7 20260608
- docs(wiki): expand documentation with tree structure support
- feat(wiki): add hierarchical structure support for wiki content
- refactor(search): replace empty list returns with proper exception handling
- docs(websearch): enhance documentation with detailed architecture and examples
- test(websearch): switch from Bocha to Baidu Qianfan search provider
- refactor(websearch): simplify search result processing in WebSearchTool
- feat(baidu): add Baidu Qianfan Search Provider implementation
- refactor(tools): make ToolExecutor interceptors immutable and improve initialization

---
- docs(wiki): 扩展 Wiki 文档，说明树形结构支持。
- feat(wiki): 为 Wiki 内容增加层级结构支持。
- refactor(search): 将返回空列表改为适当的异常处理。
- docs(websearch): 完善网页搜索文档，补充详细架构说明和示例。
- test(websearch): 将网页搜索测试的提供方从 Bocha 切换为百度千帆。
- refactor(websearch): 简化 WebSearchTool 中的搜索结果处理。
- feat(baidu): 新增百度千帆搜索提供方实现。
- refactor(tools): 将 ToolExecutor 拦截器设为不可变，并改进初始化流程。


## v2.1.6 20260605
- feat(chat): add conversation and account context identifiers
- feat(chat): enable context attribute inheritance in continuous conversations
- feat(chat): add context attributes support for chat operations

---
- feat(chat): 为聊天操作增加会话和账户上下文标识。
- feat(chat): 支持连续对话继承上下文属性。
- feat(chat): 为聊天操作增加上下文属性支持。


## v2.1.5 20260603
- docs(website): update documentation with new features and WebSearch support
- docs(chat): add WebSearch documentation
- chore(demos): update websearch demo version to use revision property
- feat(demos): add websearch demo module
- feat(websearch): add comprehensive web search functionality with multiple provider support

---
- docs(website): 更新网站文档，介绍新功能和 WebSearch 支持。
- docs(chat): 新增 WebSearch 文档。
- chore(demos): 更新网页搜索演示版本配置，改用 revision 属性。
- feat(demos): 新增网页搜索演示模块。
- feat(websearch): 新增完整的网页搜索功能并支持多个提供方。


## v2.1.4 20260601
- docs(menu): add subagent and text2sql interceptor menu items
- refactor(web): refactor HTTP client utilities and reader providers
- feat(demo): enhance todo list demo with step-by-step web content fetching
- refactor(todo): update todoWriteTool parameter and response handling
- feat(todo): add parameter annotation for todoWrite method
- feat(tools): integrate TodoWriteTool and WebFetchTool into common tools
- feat(demos): add todolist demo application
- feat(web): add adaptive web reader router with scoring engine
- fix(core): validate ToolParam annotation presence in JavaMethodTool
- feat(tool): add TodoWrite tool for managing structured task lists
- chore(demos): add maven deploy skip property to all demo modules
- feat(demos): add subagent demo module
- feat(subagent): add subagent framework with background task execution support
- refactor(core): make Metadata.asMap method private
- refactor(core): rename MethodTool to JavaMethodTool and update tool parameter handling
- fix: Fix the bug where validateError always returns nul
- refactor(text2sql): simplify constructor and remove unused formatting utilities
- refactor(text2sql): replace validation and rewrite system with interceptor architecture
- feat(core): add SQL audit interceptor and execution context support
- feat(store): add default dimension fallback for embedding operations; close #49
- refactor(text2sql): rename getDataSource to getJdbcDataSource for clarity
- refactor(BaseInfo): replace Serializable with Metadata inheritance
- feat(datasource): add custom column resolver functionality
- refactor(text2sql): update SqlRewriteContext to use DataSourceInfo
- fix(text2sql): correct table schema formatting with proper table info

---
- docs(menu): 在菜单中新增子 Agent 和 Text2SQL 拦截器入口。
- refactor(web): 重构 HTTP 客户端工具类和网页读取提供方。
- feat(demo): 增强 Todo 列表示例，逐步获取网页内容。
- refactor(todo): 更新 todoWriteTool 的参数和响应处理。
- feat(todo): 为 todoWrite 方法增加参数注解。
- feat(tools): 将 TodoWriteTool 和 WebFetchTool 集成到通用工具中。
- feat(demos): 新增 Todo 列表示例应用。
- feat(web): 新增带评分引擎的自适应网页读取路由器。
- fix(core): 在 JavaMethodTool 中校验 ToolParam 注解是否存在。
- feat(tool): 新增用于管理结构化任务列表的 TodoWrite 工具。
- chore(demos): 为所有演示模块添加 Maven 部署跳过属性。
- feat(demos): 新增子 Agent 演示模块。
- feat(subagent): 新增支持后台任务执行的子 Agent 框架。
- refactor(core): 将 Metadata.asMap 方法改为私有方法。
- refactor(core): 将 MethodTool 重命名为 JavaMethodTool，并更新工具参数处理。
- fix: 修复 validateError 始终返回 null 的问题。
- refactor(text2sql): 简化构造函数并移除未使用的格式化工具。
- refactor(text2sql): 将校验和重写系统改为拦截器架构。
- feat(core): 新增 SQL 审计拦截器和执行上下文支持。
- feat(store): 为 Embedding 操作增加默认维度回退；关闭 #49。
- refactor(text2sql): 将 getDataSource 重命名为 getJdbcDataSource，以明确其用途。
- refactor(BaseInfo): 将 BaseInfo 的 Serializable 改为继承 Metadata。
- feat(datasource): 新增自定义列解析器功能。
- refactor(text2sql): 更新 SqlRewriteContext，使其使用 DataSourceInfo。
- fix(text2sql): 使用正确的表信息修正表结构格式。


## v2.1.3 20260526
- feat(test): add Bailian search integration and provider tool enhancements
- feat(chat): add provider tool support and enhance tool serialization
- refactor(tool): update MethodTool parameter resolution and add override annotation
- refactor(docs): update document module documentation structure
- refactor(OpenAIChatRequestSpecBuilder): update tool choice condition logic
- fix(chat): handle null responses and improve content extraction logic

---
- feat(test): 增加百炼搜索集成和提供方工具增强。
- feat(chat): 增加提供方工具支持并增强工具序列化。
- refactor(tool): 更新 MethodTool 参数解析并增加 override 注解。
- refactor(docs): 更新文档模块的文档结构。
- refactor(OpenAIChatRequestSpecBuilder): 更新 OpenAIChatRequestSpecBuilder 中的工具选择条件逻辑。
- fix(chat): 处理空响应并改进内容提取逻辑。


## v2.1.2 20260514
- fix(prompt): correct failOnMissingVariable logic in template processing
- feat(prompt): add keep expression on missing variable option
- feat(prompt): add failOnMissingVariable option to PromptTemplate
- docs(homepage): update homepage features and navigation links
- docs(nav): add model router and LLM wiki documentation
- feat(router): add model routing infrastructure with load balancing and circuit breaking
- feat(embedding): add EmbeddingOptions class for embedding model configuration
- fixed: Unknown type vector
- docs(menu): add PromptTemplate to util menu and create documentation
- feat: optimize search structure and final document generation path

---
- fix(prompt): 修正模板处理中 failOnMissingVariable 的逻辑。
- feat(prompt): 增加缺失变量时保留表达式的选项。
- feat(prompt): 为 PromptTemplate 增加 failOnMissingVariable 选项。
- docs(homepage): 更新首页功能介绍和导航链接。
- docs(nav): 新增模型路由和 LLM Wiki 文档导航。
- feat(router): 新增支持负载均衡和熔断的模型路由基础设施。
- feat(embedding): 新增 EmbeddingOptions 类，用于配置嵌入模型。
- fixed: 修复未知的 vector 类型问题。
- docs(menu): 将 PromptTemplate 加入工具菜单并创建相应文档。
- feat: 优化搜索结构与最终文档生成路径。


## v2.1.1 20260426
- refactor(bom): update dependency management structure
- feat(dependencies): add tool and search engine dependencies
- refactor(parser): replace direct JSON path evaluation with JSON utility methods
- fix: The issue of unassigned scores returned by the ES search engine

---
- refactor(bom): 调整 BOM 依赖管理结构。
- feat(dependencies): 增加工具和搜索引擎依赖。
- refactor(parser): 使用 JSON 工具方法替代直接的 JSON 路径求值。
- fix: 修复 ES 搜索引擎返回未赋值评分的问题。


## v2.1.0 20260422
- refactor(chat): rename needReasoningContentForToolMessage to preserveThinkingEnable
- feat(wiki): add method to build XML representation of wikis
- feat(wiki): add wiki module with Wiki entity and tool integration
- refactor(skills): simplify stream mapping in SkillsTool

---
- refactor(chat): 将 needReasoningContentForToolMessage 重命名为 preserveThinkingEnable。
- feat(wiki): 新增将 Wiki 构建为 XML 表示形式的方法。
- feat(wiki): 新增 Wiki 模块、Wiki 实体及工具集成。
- refactor(skills): 简化 SkillsTool 中的流映射处理。


## v2.0.9 20260417
- feat(chat): add weather tool integration with location parameter enhancement
- refactor(tool): refactor method tool parameter handling with improved array and object type support
- feat(milvus): add configurable primary key type support
- refactor(store): change document store methods visibility to protected
- fix(milvus): correct primary key type handling in vector store

---
- feat(chat): 集成天气工具并增强位置参数支持。
- refactor(tool): 重构方法工具的参数处理，改进数组和对象类型支持。
- feat(milvus): 为 Milvus 增加可配置的主键类型支持。
- refactor(store): 将文档存储方法的可见性改为 protected。
- fix(milvus): 修正向量存储中的主键类型处理。


## v2.0.8 20260409
- test(file2text): add file to text utility test cases
- feat(image): add MIME type detection from file extension
- refactor(extractor): remove duplicate file extension extraction method
- feat(extractor): enhance DOC and DOCX extractors with image support
- feat(image): add Bailian image model support and enhance size handling
- fix(image): correct image data URI format
- refactor(config): update package structure for chat model auto configurations
- fix: support num/uuid point id parsing in QdrantVectorStore doSearch
- fix: support both Long and String ID for Qdrant point ID
- fix: fix invalid long parsing for Qdrant ID and use setUuid for string IDs
- fix: Qdrant ID conversion error by using UUID instead of raw string
- fix: split error and index out of bounds in QdrantVectorStore

---
- test(file2text): 为文件转文本工具增加测试用例。
- feat(image): 支持根据文件扩展名检测 MIME 类型。
- refactor(extractor): 移除重复的文件扩展名提取方法。
- feat(extractor): 增强 DOC 和 DOCX 提取器，支持图片处理。
- feat(image): 增加百炼图像模型支持并增强尺寸处理。
- fix(image): 修正图像数据 URI 格式。
- refactor(config): 调整聊天模型自动配置的包结构。
- fix: 修复 QdrantVectorStore.doSearch 对 num/uuid 点 ID 的解析支持。
- fix: 支持 Qdrant 点 ID 使用 Long 或 String 类型。
- fix: 修复 Qdrant ID 的 Long 解析错误，并对字符串 ID 使用 setUuid。
- fix: 使用 UUID 而非原始字符串修复 Qdrant ID 转换错误。
- fix: 拆分 QdrantVectorStore 中的错误并修复索引越界问题。


## v2.0.7 20260330
- feat(milvus): add support for custom extension fields in vector store
- refactor(milvus): rename dimension field to defaultDimension for clarity
- feat(milvus): add expression adaptor support for vector store filtering
- refactor(milvus): improve search request building and add comprehensive tests
- fix(milvus): correct partition names condition check in search builder
- chore(deps): update milvus-sdk-java dependency version
- refactor(milvus): rename collectionName to defaultCollectionName and update method signatures
- refactor(store): remove partition names from SearchWrapper

---
- feat(milvus): 为 Milvus 向量存储增加自定义扩展字段支持。
- refactor(milvus): 将 dimension 字段重命名为 defaultDimension，以明确其含义。
- feat(milvus): 为向量存储筛选增加表达式适配器支持。
- refactor(milvus): 改进搜索请求构建并补充全面测试。
- fix(milvus): 修正搜索构建器中的分区名称条件检查。
- chore(deps): 更新 milvus-sdk-java 依赖版本。
- refactor(milvus): 将 collectionName 重命名为 defaultCollectionName，并更新方法签名。
- refactor(store): 从 SearchWrapper 中移除分区名称。


## v2.0.6 20260325
- fix(chat): handle null metadata in ChatOptions builder
- refactor(core): replace addMetadata with putMetadata in document operations
- feat(chat): add metadata support to ChatOptions
- refactor(config): update package structure and configuration imports
- refactor(model): move chat model classes from llm package to model.chat package
- refactor(chat): extend ChatOptions from Metadata class

---
- fix(chat): 处理 ChatOptions 构建器中的空元数据。
- refactor(core): 在文档操作中用 putMetadata 替换 addMetadata。
- feat(chat): 为 ChatOptions 增加元数据支持。
- refactor(config): 调整包结构和配置导入。
- refactor(model): 将聊天模型类从 llm 包移至 model.chat 包。
- refactor(chat): 使 ChatOptions 继承 Metadata 类。


## v2.0.5 20260318
- test(milvus): update test collection name and add document metadata
- test(file2text): add test case for http xlsx to text conversion
- feat(extractor): add Excel file extraction support
- refactor(core): change vector data type from double to float and update setVector method
- refactor(store): change score type from Double to Float across vector stores
- refactor(store): optimize Milvus vector store connection management
- feat(demo): enhance skills demo with logging and output improvements
- test(openai): add Bailian Qwen model integration test
- feat(store): add Milvus vector store implementation
- fix(store): improve error handling in vector store operations
- feat(store): add Milvus vector store implementation
- refactor(store): change visibility of vector and score fields in VectorData
- refactor(store): update StoreResult to use message and exception instead of failReason
- feat(store): add partition names support to SearchWrapper
- refactor(document): remove score field and update metadata handling

---
- test(milvus): 更新测试集合名称并添加文档元数据。
- test(file2text): 为通过 HTTP 获取的 XLSX 转文本增加测试用例。
- feat(extractor): 新增 Excel 文件提取支持。
- refactor(core): 将向量数据类型从 double 改为 float，并更新 setVector 方法。
- refactor(store): 将各向量存储中的评分类型从 Double 改为 Float。
- refactor(store): 优化 Milvus 向量存储的连接管理。
- feat(demo): 改进技能演示中的日志和输出。
- test(openai): 增加百炼 Qwen 模型集成测试。
- feat(store): 新增 Milvus 向量存储实现。
- fix(store): 改进向量存储操作的错误处理。
- feat(store): 新增 Milvus 向量存储实现。
- refactor(store): 调整 VectorData 中向量和评分字段的可见性。
- refactor(store): 更新 StoreResult，改用 message 和 exception 替代 failReason。
- feat(store): 为 SearchWrapper 增加分区名称支持。
- refactor(document): 移除文档的 score 字段并更新元数据处理。


## v2.0.4 20260312
- feat(text2sql): optimize table building logic for JDBC data sources
- refactor(core): optimize OpenAI chat message serializer parameter handling
- feat(openai): add location-based weather tool functionality
- feat(tools): enhance method tool parameter handling with JSON Schema mapping
- feat(tool): enhance MethodTool with proper JSON Schema type mapping
- fixed: es search bug, by nottyjay 2026/3/10 13:52
- fixed: chromadb bug, by nottyjay 2026/3/10 11:57

---
- feat(text2sql): 优化 JDBC 数据源的表结构构建逻辑。
- refactor(core): 优化 OpenAI 聊天消息序列化器的参数处理。
- feat(openai): 新增基于位置的天气工具功能。
- feat(tools): 通过 JSON Schema 映射增强方法工具的参数处理。
- feat(tool): 为 MethodTool 增加正确的 JSON Schema 类型映射。
- fixed: 修复 Elasticsearch 搜索问题（nottyjay，2026/3/10 13:52）。
- fixed: 修复 ChromaDB 问题（nottyjay，2026/3/10 11:57）。


## v2.0.3 20260306
- feat: Search engines support element data filtering
- feat(parser): Support latest vllm output format with multiple possible reasoning field names

---
- feat: 搜索引擎支持元素数据筛选。
- feat(parser): 支持 vLLM 最新输出格式中的多种推理字段名称。


## v2.0.2 20260304
- feat(file2text): add encoding detection utility for file extraction
- fix(template): update ChartConfigTool markdown template format
- feat(text2sql): add chart configuration tool for data visualization
- refactor(text2sql): enhance tool descriptions and parameter validation for SQL query tools
- refactor(core): simplify tool calls check in AiMessageResponse

---
- feat(file2text): 新增文件提取编码检测工具。
- fix(template): 更新 ChartConfigTool 的 Markdown 模板格式。
- feat(text2sql): 新增用于数据可视化的图表配置工具。
- refactor(text2sql): 改进 SQL 查询工具的描述和参数校验。
- refactor(core): 简化 AiMessageResponse 中对工具调用的检查。


## v2.0.1 20260302
- docs(nav): update Text2SQL menu item text in Chinese documentation
- refactor(text2sql-demo): remove unused table name configuration
- docs(chat): update text2sql development documentation
- feat(text2sql): enhance SQL validation with structured results
- chore(build): update maven configuration and exclude demo modules from publish
- refactor(text2sql): replace filter functions with collection-based table and column filtering
- docs(chat): update text2sql documentation references
- feat(text2sql): add SQL validation and rewriting components with entity refactoring
- chore(project): rename data module to text2sql

---
- docs(nav): 更新中文文档导航中的 Text2SQL 菜单名称。
- refactor(text2sql-demo): 移除 Text2SQL 演示中未使用的表名配置。
- docs(chat): 更新 Text2SQL 开发文档。
- feat(text2sql): 增强 SQL 校验并提供结构化结果。
- chore(build): 更新 Maven 配置，发布时排除演示模块。
- refactor(text2sql): 将筛选函数改为基于集合的表和列筛选。
- docs(chat): 更新 Text2SQL 文档引用。
- feat(text2sql): 新增 SQL 校验和重写组件，并重构相关实体。
- chore(project): 将 data 模块重命名为 text2sql。


## v2.0.0 20260301
- docs(readme): update documentation with comprehensive framework overview
- docs(intro): update framework description from application to agent development
- docs(homepage): update homepage content to reflect new framework features
- docs(chat): update MCP documentation with configuration structure and protocol details
- docs(chat): update skills documentation title
- docs(nav): add Text2SQL documentation to navigation menu
- fix(config): update model configuration to use Qwen3.5-35B-A3B
- perf(prompt): increase max attached message count limit
- fix(demo): update model configuration and improve stream output handling
- refactor(SseClient): reorder method execution sequence
- fix(chat): add stack trace printing in stream response failure handling
- chore(i18n): translate Chinese comments and strings to English in DataTools
- feat(mcp): add streamable transport support to MCP client
- feat(data): initialize JDBC data source tables during tool building
- style(data-demo): comment out unused datasource description and user query
- chore(project): update copyright and add data module
- feat(demos): add data demo module with JDBC integration
- feat(data): add agents-flex-text2sql module
- style(skills): remove excessive indentation from tool description template
- feat(util): add high-performance type converter utility
- feat(util): add numeric string validation method
- feat(tool): enhance method parameter type handling with generic support
- refactor(convert): remove converter implementations and service
- docs(chat): add comprehensive skills documentation for AgentsFlex framework
- docs(readme): add skills capability to documentation
- fix(skills): update demo to handle PDF generation and improve response handling
- feat(message): add hasToolCalls method to AiMessage
- chore(deps): update dependency versions to use revision property
- feat(skills): add AI tutor skill with YouTube transcript capability
- feat(project): add demos module with helloworld example
- feat(skill): add skills module
- feat(tool): replace shell module with commons module for enhanced tooling
- refactor(prompt): simplify message imports and enhance MemoryPrompt API
- fix(tool): set default type to string for Parameter class
- refactor(memory): update addMessages method signature to use wildcard type
- chore(samples): remove hello world sample project and related files
- feat(tool): enhance MethodTool to automatically extract enum values from parameter types

---
- docs(readme): 更新 README，全面介绍框架概览。
- docs(intro): 将框架定位从应用开发改为 Agent 开发。
- docs(homepage): 首页内容更新以体现框架新特性。
- docs(chat): 更新 MCP 文档，补充配置结构和协议细节。
- docs(chat): 更新技能文档标题。
- docs(nav): 将 Text2SQL 文档加入导航菜单。
- fix(config): 更新模型配置，使用 Qwen3.5-35B-A3B。
- perf(prompt): 提高可附加消息数量上限。
- fix(demo): 更新演示模型配置并改进流式输出处理。
- refactor(SseClient): 调整 SseClient 的方法执行顺序。
- fix(chat): 在流式响应失败处理中输出堆栈信息。
- chore(i18n): 将 DataTools 中的中文注释和字符串翻译为英文。
- feat(mcp): 为 MCP 客户端增加可流式传输支持。
- feat(data): 构建工具时初始化 JDBC 数据源表。
- style(data-demo): 注释掉未使用的数据源描述和用户查询。
- chore(project): 更新版权信息并新增 data 模块。
- feat(demos): 新增集成 JDBC 的 data 演示模块。
- feat(data): 新增 agents-flex-text2sql 模块。
- style(skills): 移除工具描述模板中的多余缩进。
- feat(util): 新增高性能类型转换工具。
- feat(util): 新增数字字符串校验方法。
- feat(tool): 增强方法参数类型处理，支持泛型。
- refactor(convert): 移除转换器实现及服务。
- docs(chat): 新增 AgentsFlex 框架的完整技能文档。
- docs(readme): 在文档中补充技能能力说明。
- fix(skills): 更新技能演示以处理 PDF 生成并改进响应处理。
- feat(message): 为 AiMessage 增加 hasToolCalls 方法。
- chore(deps): 更新依赖版本配置，使用 revision 属性。
- feat(skills): 新增 AI 导师技能，支持获取 YouTube 字幕。
- feat(project): 新增包含 helloworld 示例的 demos 模块。
- feat(skill): 新增 skills 模块。
- feat(tool): 用 commons 模块替换 shell 模块，以增强工具能力。
- refactor(prompt): 简化消息导入并增强 MemoryPrompt API。
- fix(tool): 将 Parameter 类的默认类型设为 string。
- refactor(memory): 更新 addMessages 方法签名，使用通配符类型。
- chore(samples): 移除 hello world 示例项目及相关文件。
- feat(tool): 增强 MethodTool，使其能从参数类型中自动提取枚举值。


## v2.0.0-rc.9 20260225
- refactor(mcp): replace hardcoded "stdio" with DEFAULT_TRANSPORT_TYPE constant
- feat(mcp): add SSE transport support


## v2.0.0-rc.8 20260225
- refactor(client): update reflection field access in HttpStreamTransportFactory
- feat(client): add environment variables support to stdio transport factory
- feat(client): add http transport factory support
- refactor(client): remove hardcoded request timeout in McpClientDescriptor
- refactor(client): simplify StdioTransportFactory implementation
- feat(client): enhance HTTP SSE transport with header customization and URL trimming
- chore(build): ignore .env files in version control
- chore(build): update MCP version and remove unused dependency
- test(client): add unit tests for MDLMcpClientManager
- refactor(mcp): update JSON mapper and enhance transport configuration
- docs(agent): update ReAct agent prompt template documentation


## v2.0.0-rc.7 20260213
- feat: Alibaba Cloud vector failure returns reason for failure
- fix: ElasticSearch retrieval failure issue


## v2.0.0-rc.6 20260127
- fix(core): update message retrieval and context handling in streaming components
- feat(http): add proxy authentication support to OkHttpClientUtil
- feat(github): add issue templates for bug reports and documentation feedback


## v2.0.0-rc.5 20260127
- feat(core): add JSON error message detection and enhance embedding model error handling
- feat(test): add ChatOptions support and enhance stream testing utilities
- refactor(chat): rename extra field to extraBody in ChatOptions
- fix(stream): handle failure flag properly in stream client listener
- refactor(core): remove unused string utility and simplify thinking protocol logic
- refactor(chat): rename variable for clarity in OpenAI request builder
- refactor(chat): rename extra field to extraBody in ChatOptions
- refactor(chat): remove default thinking protocol handling and add dynamic protocol detection
- feat(chat): add thinking protocol support for chat configurations


## v2.0.0-rc.4 20260123
- fix: Optimizing Alibaba Cloud vector database vector failure prompt
- feat(embedding): add dimensions and user support to embedding options
- feat(document): add MarkdownHeaderSplitter for hierarchical document splitting
- feat(chat): add reasoning content support for tool messages in chat configuration


## v2.0.0-rc.3 20260112
- feat(readme): add MCP capabilities to the list of features
- fix(openai): remove unsupported top_k parameter from openai request
- fix(openai): handle JSON parsing errors in OpenAI chat client
- refactor(ollama): update configuration defaults and parameter naming
- chore(ollama): clean up request spec builder code
- refactor(qwen): remove response format option from QwenChatOptions
- feat(chat): add response format support to chat options
- chore(build): remove mvn17.sh script
- feat(mcp): add methods to access client descriptor and health checker


## v2.0.0-rc.2 20260108
- fix(deps): update POI dependencies and remove slf4j-simple
- fix(http): add null check for request headers in HttpClient


## v2.0.0-rc.1 20260106
- fix(OpenAIChatMessageSerializer): Added null check for parameters array to prevent NPE


## v2.0.0-beta.9 20260105
- refactor(stream): remove content check in stream client listener
- fix(mcp): handle duplicate client registration properly prevent resource leaks when client is re-registered
- refactor(message): rename shouldNewCall method to isNewCall for clarity
- refactor(message): optimize tool call comparison logic in AiMessage
- test(openai): update OpenAI chat model test with tool call support


## v2.0.0-beta.8 20260104
- fix(observability): correct OpenTelemetry propagator detection logic
- fix(observability): improve OpenTelemetry SDK registration check
- feat(observability): add OpenTelemetry SDK reuse check


## v2.0.0-beta.7 20260104
- refactor(docs): update MCP client method name in documentation
- docs(chat): update MCP documentation with JDK version requirements
- chore(build): set maven compiler properties to Java 8
- docs(chat): add comprehensive MCP client integration guide
- refactor(client): rename getClient to getMcpClient for clarity
- refactor(mcp): move client-related classes to dedicated package
- test(mcp): add comprehensive unit tests for McpClientManager
- feat(config): add MCP server configuration file and Added mcp-servers.json with everything server configuration for test
- refactor(mcp): replace McpRootConfig with McpConfig for server specifications
- feat(mcp): add exception handling for MCP tool calls
- fix(mcp): handle null and single text content in tool invocation
- feat(mcp): add MCP tool retrieval functionality
- feat(mcp): add McpTool implementation for MCP tool integration
- feat(tool): add defaultValue property to Parameter class
- chore(license): Updated copyright year from 2025 to 2026
- (mcp):feat add Model Context Protocol client management module



## v2.0.0-beta.6 20251230
- refactor(core):   Replace clearFullMessage with finalizeFullMessage to properly handle content
- fix(stream): clear full message content on stream completion
- test(openai): update OpenAI chat model test configuration and weather function
- refactor(OpenAIChatMessageSerializer): update tool message handling and serialization
- feat(chat): add tool message support with compatibility for models that don't support native format
- refactor(chat): update ChatConfig tool support methods and remove unused field
- test(utils): add ChatModelTestUtils for stream testing
- refactor(stream): simplify message handling and stop logic in BaseStreamClientListener
- refactor(message): update AiMessage delta completion logic



## v2.0.0-beta.5 20251219
- test(openai): remove unnecessary thread sleep in chat model tests
- feat(chat): add includeUsage option for streaming responses
- feat(openai): add stream chat test for bailian model
- feat(core): add stopped flag and improve stream listener logic
- fix(stream): handle final delta correctly in stream client listener and Wrapped final message notification in try-finally block
- feat(openai): add support for extra options in chat request
- docs(models): update embedding model translation



## v2.0.0-beta.4 20251210
- fix(core):优化AI消息增量更新的空值判断
- fix(core):修复工具调用合并逻辑
- chore(deps): 移除嵌入模型相关依赖配置
- fix(message):优化 ToolCall 参数解析逻辑
- feat(core):优化聊天模型和客户端实现
- fix: embedding module packaging
- feat(bom): 添加嵌入模型依赖项


## v2.0.0-beta.2 20251202
- 修复：修复 Maven 依赖异常，更新版本号，感谢 @jieven

## v2.0.0-beta.1 20251126
- 移除 Chain 模块，合并到 Tinyflow
- 移除 documentParser 模块
- 移除 DocumentLoader 模块
- 新增 file2text 模块
- 新增 observability 模块
- 新增 RAG 执行 AI 对文档进行拆分
- 修改 LLM 为 ChatModel
- 修改 LLMClient 为 StreamClient
- 修改 LLMClientListener 为 StreamClientListener
- 修改 LLMConfig 为 ChatConfig
- 修改 Function 为 Tool
- 重命名 PromptFormat 为 MessageFormat
- 重命名 TextPromptTemplate 为 PromptTemplate
- 重命名 TextPrompt 为 SimplePrompt
- 重命名 HistoriesPrompt 为 MemoryPrompt
- 重命名 HumanMessage 等合并为 UserMessage


## v1.4.2 20251117
- 新增：新增本地 Token 计算的相关内容，方便在某些情况下无法获取外部 token 时使用
- 新增: 新增 file2text 模块
- 新增: Chain 支持主动去 暂停执行 或 恢复执行
- 新增：feat: 新增可观测的相关能力
- 优化：重构移动 ReAct 的包到 agents 目录下
- 优化：优化 Chain.addEdge 自动为没有 id 的 edge 添加 id
- 优化：Chain.addNode 自动为 node 添加 inwardEdges 和 outwardEdges
- 优化：优化 ChainHolder 的属性类型定义，方便准确序列化
- 优化：ChainEdge 移除无用的定义



## v1.4.1 20251023
- 新增：prompt 格式化新增 `{{ aa ?? bb ?? 'default'}}` 取值语法
- 优化：优化 chain.get 方法获取数据的性能
- 优化：移除 gitee 旧的 api 支持（官方已下架）


## v1.4.0 20251020
- 修复： computeCost 可能等于 null 而出现 NPE 的问题


## v1.3.9 20251019
- 新增: 添加 Chain 关于算力消耗配置的功能
- 新增: Chain 添加 loopNodeExecutionLimit 配置，保护由于用户配置不当可能造成死循环执行的问题
- 新增: 优化监听器，当多个监听器发生时，有监听器发生错误不影响其他监听器执行
- 新增: Node 支持配置积分消耗的计算逻辑和表达式
- 新增: Chain 的取值支持三目运算
- 修复:避免截断后添加 systemMessage 时导致 memory 中的 systemMessage 越来越多


## v1.3.8 20251010
- 新增：图片消息添加多张图片的支持
- 新增：大模型节点添加图片识别的能力
- 新增：大模型节点支持多种 json 格式输出
- 优化：优化 okHttpclient 的请求机制，更轻量化
- 优化：优化 OkHttpClientUtil 的配置支持环境变量
- 优化：ImageUtil 支持自动添加 base64 url 前缀


## v1.3.7 20250929
- 新增：支持 Chroma 向量数据库（1.1.10），目前只支持单租户，单数据库（有默认且可配置），感谢 @joe.wen
- 新增：TextPromptTemplate.formatToString 添加 escapeJson 参数配置的支持


## v1.3.6 20250924
- 修复：ConfirmNode 必须勾选必填才能正确进行数据确认的问题


## v1.3.5 20250917
- 新增: 新增 ChainNodeValidator 用于给 Node 自定义其验证器
- 新增: 新增 ChainNode.validate 方法，用于校验其数据是否完善
- 新增: 工作流执行新增节点算力消耗的定义
- 新增: getParameterValues 通过 LinkedHashMap 返回属性，支持参数顺序
- 优化：优化 HumanMessage 类的函数处理逻辑
- 优化: 重构 Chain 的验证逻辑
- 修复: 修复 Parameter 为非必填，但是也必须输入参数的问题
- 修复: 在 js 执行节点可能出现 java.lang.NoClassDefFoundError: com/ibm/icu/number/Notation 错误的问题
- 修复：正则表达式 `Action Input: (\{.<em>?})` 在匹配时会漏掉最后一个 `"}"` 的问题，感谢 @狂野流星


## v1.3.4 20250817
- 新增：Parameter 新增 formPlaceholder 属性


## v1.3.3 20250806
- 优化：优化合并 ConfirmParameter 到 Parameter，以支持更多的场景


## v1.3.2 20250731
- 优化：优化 AiMessageResponse.getFunctionCallers 方法
- 修复：多轮 tool call 时,获取最后一条 HumanMessage 错误的问题
- 修复：Chain 的 Parameter 类型为 Array 时，内容固定值无法解析的问题


## v1.3.1 20250722
- 新增：ChatOptions 新增 extra 配置，用于自定义大模型的参数内容
- 修复：节点异步执行的情况下，可能出现 check 不正确的问题
- 修复：jsExecNode 无法转换结果为 JsonObject 的问题
- 优化：优化 getNodeContext 方法，只需要传入 id 值
- 优化：移除 Moonshot ，使用 openai 替代


## v1.2.9 20250718
- 优化：优化 parent 和 children 的过度设计，使之逻辑更加简洁
- 修复：修复 Node 包含子的 chain 时，会导致 json 解析错误的问题


## v1.2.8 20250715
- 新增: ReActAgent 添加 ChatOptions 的设置能力
- 新增: ConfirmParameter 添加更多的配置参数支持
- 优化: 优化 getParameterValues 的错误信息
- 优化: 移除 chain 非必要的 error 日志
- 优化: 优化 Chain.getParameterValues


## v1.2.7 20250713
- 新增：代码执行节点添加 “_context” 对象
- 新增：新增 Chain.toJSON() 和 Chain.fromJSON() 方法
- 新增：新增 ConfirmNode 用于支持用户手动确认的场景
- 优化：优化 Chain.getParameterValues 方法
- 优化：移动 Chain 监听器的相关类到 listener 包里去


## v1.2.6 20250709
- 新增: Chain 新增 getNodeExecuteResult 方法
- 优化：优化重构 EdgeCondition 和 NodeCondition 方法


## v1.2.5 20250707
- 新增：新增 Audio 多模态的支持
- 新增：新增 ReActMessageBuilder，允许用户构建自定义的消息
- 优化：feat: 修改 TextAndImageMessage 和 TextAndAudioMessage 为 HumanImageMessage 和 HumanAudioMessage
- 修复：DeepseekLlm 无法自动注入，配置 factories 文件


## v1.2.4 20250701
- 新增：在节点执行出错时，添加必要的错误日志输出
- 新增：大模型 Parameter 添加子 Parameter 的配置支持
- 新增：ReActAgent 添加 continueOnActionJsonParseError 和 continueOnActionInvokeError 配置
- 修复：修复 EmbeddingModel.dimensions() 错误信息不友好的问题
- 修复：tool call第二次请求模型时缺少了tools信息 close #ICG584


## v1.2.3 20250626
- 新增：节点添加循环执行的配置能力
- 新增：新增 starter 中 deepseek 的配置支持，openai 可以指定 chatpath 属性
- 新增：OpenAILlm 支持自定义 HttpClient
- 优化：优化 bom 模块依赖冲突 close #ICG2TD
- 优化：优化 ReActAgent 代码，新增更多的监听支持
- 优化：优化 OkHttpClientUtil 的默认参数
- 优化：重命名 JavascriptStringCondition 为 JsCodeCondition
- 修复：修复 Gitee 生成图片错误的问题
- 文档：更新 chain 的相关文档
- 文档：更新优化 LLM 示例代码
- 文档：优化 prompt 示例代码
- 文档：节点循环示例代码


## v1.2.2 20250618
- 新增：新增 es 和 lucene 搜索引擎


## v1.2.0 20250614
- 新增：新增 "default" rerank 模型，用于对接多个不同的 rerank 服务
- 新增：新增 ReAct Agent
- 优化：挂起-恢复执行逻辑优化，每次执行节点移除挂起节点列表中该节点


## v1.1.8 20250605
- 新增：阿里云增加余弦相似度得分回显
- 修复: 修正 Milvus 下 COSINE 相似度计算方法



## v1.1.7 20250604
- 修复：使用 qwen-plus 调用 function_call 没有正确拼接大模型返回的参数问题
- 修复: 修复 DeepseekLlmUtil 类型转换错误
- 修复: HistoriesPrompt 的 toMessages 可能多次添加 systemMessage 的问题



## v1.1.5 20250603
- 修复：修复 CodeNode 的 js 无法通过 "." 调用 map 数据的问题



## v1.1.4 20250530
- 新增: 为 ChainStartEvent 和 ChainResumeEvent 添加获取初始化参数的功能
- 优化: 优化 JsExecNode 在每次执行脚本时新建一个独立 Context
- 优化: 优化 Event 的 toString
- 修复： node 的状态在执行时未自动变化的问题



## v1.1.3 20250527
- 修复：修复阿里云百炼 text-embedding-v3 向量化使用 milvus 使用默认向量模型导致两次维度不一致问题
- 修复：qwen3 非流式返回设置 enable_thinking 为 false



## v1.1.2 20250524
- 新增: StreamResponseListener 添加 onMatchedFunction 方法
- 新增: 添加 openai 兼容 api 的其他第三方 api 测试
- 优化: 添加 FunctionPrompt 的 toString 方法
- 优化: 优化 ImagePrompt 的方法
- 优化: 优化 ToolPrompt 支持多个方法调用
- 优化: 优化 Stream 模型下的 Function Call
- 优化: 优化 SseClient 的 tryToStop 方法
- 优化: 优化 FunctionCall 以及添加 toString 方法
- 优化: 优化 OpenAILlm.java



## v1.1.1 20250522
- 新增：新增 NodeErrorListener 用于监听 node 的错误情况
- 优化：重构 ChainErrorListener 的参数顺序
- 优化：优化 getParameterValues 的默认值获取



## v1.1.0 20250516
- 优化：增强 LLM 的 markdown 包裹优化
- 优化：重命名 StringUtil.obtainFirstHasText 方法名称为  getFirstWithText
- 修复：修复大模型节点，返回 json 内容时不正确的问题
- 修复：修复 EndNode 在输出固定值时出现 NPE 的问题



## v1.0.9 20250513
- 新增: Chain 添加 reset 方法，使之调用后可以执行多次
- 优化：不允许设置默认 EmbeddingOptions 配置的 encodingFormat
- 优化：修改模型思考过程的设置，让 content 和 reasoningContent 输出内容一致，感谢 @Alex



## v1.0.8 20250511
- 优化：优化 elasticSearch 用户自定义集合名称就用用户自定义集合，没有传就用默认集合名称
- 优化：从命名 TextPromptTemplate.create 方法名称为 TextPromptTemplate.of，更加符合 “缓存” 的特征
- 修复：修复 openSearch 存储报错问题
- 文档：添加提示词相关文档
- 文档：添加 “模板缓存” 的相关文档
- 测试：添加 milvus 向量存储用法示例测试类，感谢 @lyg



## v1.0.7 20250508
- 新增: 添加 Milvus 的相识度返回
- 新增: Chain.getParameterValues 添加对固定数据格式填充的能力
- 优化: Parameter 添加 dataType 默认数据
- 优化: TextPromptTemplate.create 添加缓存以提高性能



## v1.0.6 20250507
- 新增: 增加 qdrant 向量数据库支持
- 优化: 重构 TextPromptTemplate，使其支持更多的语法
- 优化: 优化 pom 管理



## v1.0.5 20250430
- 新增: 允许通过 ChatOptions 在运行时动态替换模型名称
- 新增：增加是否开启思考模式参数，适用于 Qwen3 模型
- 新增：Document 增加文档标题
- 新增：增强知识库查询条件
- 新增：优化 Chain 的 get 逻辑，支持获取对象的属性内容
- 测试：添加通过 OpenAI 的 API 调用 Gitee 进行图片识别
- 测试：添加 chain 的数据获取测试



## v1.0.4 20250427
- 新增: 为 VectorData 添加 score 属性，统一文档 score 字段
- 优化：重构 Chain 的异步执行逻辑



## v1.0.3 20250425
- 新增: deepseek-r1 推理过程增量输出改为完整输出和内容的输出保持一致，感谢 @liutf
- 新增: 增加 QwenChatOptions，让通义千问支持更多的参数，感谢 @liutf
- 新增：新增 ChainHolder，用于序列化 ChainNode，以支持分布式执行
- 优化：优化 Chain，在暂停时抛出异常



## v1.0.2 20250412
- feat: add JavascriptStringCondition
- refactor: move "description" property to ChainNode
- test: add ChainConditionStringTest

---
- 新增：添加 JavascriptStringCondition 条件
- 重构：移动 "description" 属性到 ChainNode
- 测试：添加 ChainConditionStringTest 测试



## v1.0.1 20250411
- fix: LlmNode can not return the correct result if outType is text
- fix: TextPromptTemplate can not parse `{{}}`

---
- 修复：修复 LlmNode 当配置 outType 时，不能返回正确结果的问题
- 修复：TextPromptTemplate 无法可以解析 `{{}}` 的问题



## v1.0.0 20250407
- fix: fixed NodeContext.isUpstreamFullyExecuted() method
- feat: add "concurrencyLimitSleepMillis" config for SparkLlm
- feat: openai add chatPath config and embed path config
- feat: HistoriesPrompt add temporaryMessages config

---
- 修复：NodeContext.isUpstreamFullyExecuted() 方法判断错误的问题
- 新增: SparkLlm 添加 concurrencyLimitSleepMillis 配置
- 新增: openai 添加 chatPath 配置和 embed path 配置
- 新增: HistoriesPrompt 添加 temporaryMessages 配置



## v1.0.0-rc.9 20250331
- feat: Added support for vector database Pgvector, thanks @daxian1218
- feat: Chain added "SUSPEND" state and ChainSuspendListener listener
- feat: Chain's RefType added "fixed" type.
- feat: Chain's Parameter added "defaultValue"
- feat: Chain added ChainResumeEvent event
- feat: ChainNode added "awaitAsyncResult" property configuration
- refactor: Return the complete response and answer information of coze chat to obtain complete information such as conversation_id, thanks @knowpigxia
- refactor: Optimize the implementation details of RedisVectorStore
- refactor: Chain removed OnErrorEvent and added ChainErrorListener instead
- refactor: Rename BaseNode's "getParameters" method to "getParameterValues"
- refactor: Rename Chain's event and remove the On prefix

---
- 新增：新增向量数据库 Pgvector 的支持，感谢 @daxian1218
- 新增：Chain 新增 "SUSPEND" 状态以及 ChainSuspendListener 监听
- 新增：Chain 的 RefType 新增  "fixed" 类型。
- 新增：Chain 的 Parameter 新增 "defaultValue"
- 新增：Chain 新增 ChainResumeEvent 事件
- 新增：ChainNode 新增  "awaitAsyncResult" 属性配置
- 优化：返回 coze chat 完整的 response、answer 信息，以便获取 conversation_id 等完整信息，感谢 @knowpigxia
- 优化：优化 RedisVectorStore 的实现细节
- 优化：Chain 移除 OnErrorEvent 并新增 ChainErrorListener 代替
- 优化：重命名 BaseNode 的 "getParameters" 方法为 "getParameterValues"
- 优化：重命名 Chain 的事件，移除 On 前缀



## v1.0.0-rc.8 20250318
- feat: Added LLM support for siliconflow, thanks @daxian1218
- feat: Chain's dynamic code node supports running Javascript scripts, thanks @hhongda
- feat: Removed deepseek's invalid dependency on openai module, thanks @daxian1218
- feat: Optimized EmbeddingModel and added direct embedding of String

---
- 新增：新增 LLM 对 siliconflow（硅基流动）的支持，感谢 @daxian1218
- 新增：Chain 的动态代码节点支持运行 Javascript 脚本，感谢 @hhongda
- 优化：移除 deepseek 无效的依赖 openai 模块，感谢 @daxian1218
- 优化：优化 EmbeddingModel，添加直接对 String 的 embed



## v1.0.0-rc.7 20250312
- feat: Added the tool of adding reasoning content to the return message, supporting deepseek's reasoning return, thanks @rirch
- feat: Added support for vectorexdb embedded version, no need to deploy database separately, thanks @javpower
- feat: Added support for accessing Tencent's large model language, Wensheng graph model and vectorization interface, thanks @sunchanghuilinqing
- feat: Support for docking Doubao doubao-1-5-vision-pro-32k multimodal model and Wensheng graph, thanks @wang110wyy
- feat: Added Wensheng graph model of Alibaba Bailian platform, thanks @sunchanghuilinqing
- feat: Added VLLM-based large model access, thanks @sunchanghuilinqing
- feat: Added LogUtil for log output
- feat: Optimized the relevant code logic of DnjsonClient
- fix: The problem of too long uid of Spark large model, thanks @wu-zhihao
- fix: ChatStream of Ollama Llm An error occurred when actively closing the stream
- fix: Fixed an issue where the endpoint configuration of OllamaProperties was incorrect by default

---
- 新增：添加在在返回消息中增加推理内容的功能，支持 deepseek 的推理返回，感谢 @rirch
- 新增：添加 vectorexdb 内嵌版本支持，无需额外部署数据库，感谢 @javpower
- 新增：添加接入腾讯大模型语言、文生图模型与向量化接口的支持，感谢 @sunchanghuilinqing
- 新增：对接豆包 doubao-1-5-vision-pro-32k 多模态模型以及文生图的支持，感谢 @wang110wyy
- 新增：新增阿里百炼平台的文生图模型，感谢 @sunchanghuilinqing
- 新增：新增基于 VLLM 部署大模型接入，感谢 @sunchanghuilinqing
- 新增：新增 LogUtil 用于输出日志
- 优化：优化 DnjsonClient 的相关代码逻辑
- 修复：星火大模型的 uid 太长的问题，感谢 @wu-zhihao
- 修复：Ollama Llm 的 chatStream 主动关闭流时发生错误的问题
- 修复：修复默认情况下 OllamaProperties 的 endpoint 配置错误的问题



## v1.0.0-rc.6 20250220
- feat: Springboot's automatic configuration class for Ollama
- feat: Added ToolPrompt tool to facilitate the use with Function Call
- refactor: Change openAi to openAI
- refactor: Optimize LlmNode and TextPromptTemplate
- refactor: Upgrade related dependencies to the latest version
- refactor: Optimize the empty user prompt words defined during the LlmNode runtime
- refactor: Move the package name of tools to the directory chatModel (destructive update!!!)
- refactor: Refactor InputParameter and OutputKey to merge into Parameter (destructive update!!!)
- fix: Use the openai interface to connect to the local ollama to build a large model, and multiple tool definitions are called abnormally
- fix: Fix the problem that agents-flex-bom cannot pull group code

---
- 新增：Springboot 对 Ollama 的自动配置类
- 新增：新增 ToolPrompt 功能，方便配合 Function Call 的使用
- 优化：修改 openAi 为 openAI
- 优化：优化 LlmNode 和 TextPromptTemplate
- 优化：升级相关依赖到最新版本
- 优化：优化  LlmNode 运行期定义空的用户提示词
- 优化：移动 tools 的包名到目录 chatModel（破坏性更新 !!!）
- 优化：重构 InputParameter 和 OutputKey 合并到 Parameter（破坏性更新 !!!）
- 修复：使用 openai 接口对接本地 ollama 搭建大模型，多个函数定义调用异常
- 修复：修复 agents-flex-bom 无法拉群代码的问题



## v1.0.0-rc.5 20250210
- feat: Added support for VectoRex vector database
- feat: Added support for DeepSeek large models
- feat: ImagePrompt adds support for local files, Stream and Base64 configurations
- refactor: agents-flex-bom facilitates one-click import of all modules

---
- 新增：添加 VectoRex 向量数据库的支持
- 新增：增加 DeepSeek 大模型的支持
- 新增：ImagePrompt 添加本地文件、Stream 和 Base64 配置的支持
- 优化：agents-flex-bom 方便一键导入所有模块



## v1.0.0-rc.4 20241230
- refactor: Use pom to build and only manage versions
- refactor: Optimize the relevant code of RedisVectorStore
- refactor: BaseNode.getChainParameters() method
- refactor: Optimize Chain.executeForResult method

---
- 优化: 采用 pom方式构建并只做版本统一管理
- 优化: 优化 RedisVectorStore 的相关代码
- 优化: BaseNode.getChainParameters() 方法
- 优化: 优化 Chain.executeForResult 方法



## v1.0.0-rc.3 20241126
- refactor: optimize Chain.executeForResult() method
- refactor: optimize Chain events
- fix: fixed Spark payload build error
- fix: fixed qwen model unable to embed

---
- 优化: 优化 Chain.executeForResult() 方法
- 优化: 优化 Chain 的相关 event 事件
- 修复: 修复星火大模型 payload 构建错误
- 修复: 修复 qwen 大模型无法使用 Embedding 的问题



## v1.0.0-rc.2 20241118
- feat: Gitee AI adds support for Function Calling
- feat: HumanMessage adds support for toolChoice configuration
- refactor: Optimize editing node BaseNode and Maps tool classes

---
- 新增: Gitee AI 添加对 Function Calling 的支持
- 新增: HumanMessage 添加 toolChoice 配置的支持
- 优化: 优化编辑节点 BaseNode 和 Maps 工具类



## v1.0.0-rc.1 20241106
- refactor: add BaseFunction.java
- fix: spark LLM can not support v4.0
- fix: fix code node can not get the parameters

---
- 优化：新增 BaseFunction 类
- 修复：修复星火大模型不支持 v4.0 的问题
- 修复：修复代码节点无法获取参数的问题



## v1.0.0-rc.0 20241104
- refactor: refactor chatModel apis
- refactor: refactor chain and nodes
- refactor: optimize agents-flex-solon-plugin @noear_admin

---
- 优化：重构 chatModel api
- 优化：重构 chain 链路 及其相关节点
- 优化：优化 agents-flex-solon-plugin @noear_admin



## v1.0.0-beta.13 20241026
- feat: add plugin for solon framework
- refactor: optimize VectorStore delete methods
- refactor: optimize RedisVectorStore for sort by desc
- refactor: optimize SparkLLM embedding

---
- 新增：添加 solon 添加新的插件支持
- 优化: 重构 VectorStore 的 delete 方法
- 优化: 优化 RedisVectorStore 的搜索排序
- 优化: 星火大模型新增秒级并发超过授权路数限制进行重试


## v1.0.0-beta.12 20241025
- refactor：add DocumentStoreConfig
- refactor：optimize HistoriesPrompt.java
- refactor: update pom.xml in agents-flex-bom
- refactor: upgrade jedis version to "5.2.0"
- refactor: optimize RedisVectorStore
- fix: NoClassDefFoundError in jdk17: javax/xml/bind/DatatypeConverter 感谢 @songyinyin #I9AELG

---
- 优化：添加 DocumentStoreConfig，向量数据库的配置都实现 DocumentStoreConfig
- 优化：重构优化 HistoriesPrompt，使其支持更多的属性配置
- 优化：更新 agents-flex-bom 的 pom.xml
- 优化：升级 jedis 版本为 "5.2.0"
- 优化：重构 RedisVectorStore 的错误信息，使之错误信息更加友好
- 修复：修复 jdk17 下出现 NoSuchMethodError 问题，感谢 @songyinyin #I9AELG



## v1.0.0-beta.11 20240918
- feat: GenerateImageRequest add negativePrompt property
- feat: Maps Util add putOrDefault method
- feat: add siliconFlow image models
- feat: ChatOptions add "seed" property
- feat: Maps can put a child map by key
- feat: Ollama add options config
- feat: Ollama tool calling support
- feat: add StringUtil.isJsonObject method
- refactor: BaseImageRequest add extend options property
- refactor: make ImagePrompt to extends HumanMessage
- refactor: ImageResponse add error flag and errorMessage properties
- refactor: rename Image.writeBytesToFile to writeToFile
- refactor: rename "giteesd3" to "gitee"
- refactor: optimize VectorData.toString


---
- 新增：GenerateImageRequest 添加反向提示词相关属性
- 新增：Maps 工具类添加 putOrDefault 方法
- 新增：添加 siliconFlow 的图片模型的支持
- 新增: ChatOptions 添加 "seed" 属性
- 新增：Maps 可以 put 一个子 map 的功能
- 新增：新增 Ollama 的函数调用（Function Calling）的支持
- 新增：添加 StringUtil.isJsonObject 方法
- 优化：重构 BaseImageRequest 类，添加 options 属性
- 优化：重构 ImagePrompt 使之继承于 HumanMessage
- 优化：重构 ImageResponse 类，添加 error 和 errorMessage 属性
- 优化：修改 Image.writeBytesToFile 方法为 writeToFile
- 优化：重命名 "giteesd3" 为 "gitee"
- 优化：重构 VectorData.toString 方法




## v1.0.0-beta.10 20240909
- feat: Added support for RedisStore vector storage, thanks to @giteeClass
- feat: Added support for large model dialogues for Coze Bot, thanks to @yulongsheng
- feat: Automatic configuration of Springboot for ElasticSearch Store, thanks to @songyinyin
- feat: Added support for Embedding of Tongyi Qianwen, thanks to @sssllg
- feat: Added support for all text generation models of Gitee AI's serverless
- feat: Added support for all image generation models of Gitee AI's serverless
- docs: Corrected sample code errors in the documentation

---
- 新增：添加 RedisStore 的向量存储支持，感谢 @giteeClass
- 新增：新增 Coze Bot 的大模型对话支持，感谢 @yulongsheng
- 新增: ElasticSearch Store 对 Springboot 的自动配置功能，感谢@songyinyin
- 新增：新增通义千问的 Embedding 支持，感谢 @sssllg
- 新增：新增对 Gitee AI 的 serverless 所有文本生成模型的支持
- 新增：新增对 Gitee AI 的 serverless 所有图片生成模型的支持
- 文档：修正文档的示例代码错误



## v1.0.0-beta.9 20240813
- feat: add custom request header in openaiLLM https://github.com/agents-flex/agents-flex/issues/5
- feat: add https.proxyHost config for the http client, close https://github.com/agents-flex/agents-flex/issues/1
- feat: add SpringBoot3 auto config support @songyinyin
- feat: add openSearch store support @songyinyin
- fix: fix config error in QwenAutoConfiguration @songyinyin
- fix: NPE in OpenAILLmUtil.promptToEmbeddingsPayload
- fix: fix FunctionMessageResponse error in BaseLlmClientListener, @imayou
- refactor: update bom module
- refactor: optimize SparkLlm.java

---
- 新增: 添加自定义 openaiLLM 请求 api 的支持  https://github.com/agents-flex/agents-flex/issues/5
- 新增: 添加 https.proxyHost 配置的支持 https://github.com/agents-flex/agents-flex/issues/1
- 新增: 添加对 SpringBoot3 自动配置的支持 @songyinyin
- 新增: 添加使用 openSearch 用于向量数据存储的支持 @songyinyin
- 修复: 修复 QwenAutoConfiguration 配置错误的问题  @songyinyin
- 修复: 修复 OpenAILLmUtil.promptToEmbeddingsPayload 空指针异常的问题
- 修复: 修复 FunctionMessageResponse 在某些情况下出错的问题, @imayou
- 优化: 更新重构 bom 模块
- 优化: 优化 SparkLlm.java 的相关代码



## v1.0.0-beta.8 20240714
- feat: add "async" flag for the ChainNode
- feat: add Ollama LLM
- feat: add DnjsonClient for OllamaLlm
- refactor: refactor ChainCondition.java
- refactor: add throw LlmException if LLMs has error
- refactor: refactor DocumentParser
- refactor: refactor chain module
- refactor: rename GroovyExecNode.java and QLExpressExecNode.java
- refactor: add children property in Parameter
- refactor: remove unused code AsyncHttpClient.java
- refactor: use LlmException to replace LLMClientException
  fix: Milvus type mismatch for filed 'id'
- test: add LoopChain test
- test: add ollama test use openai instance
- docs: add Japanese README

---
- 新增：为 ChainNode 添加 "async" 属性标识的设置
- 新增：添加基于 Ollama 大语言模型的对接，非 openai 适配模式
- 新增：新增 DnjsonClient 用于和 Ollama 的 stream 模型对接
- 优化：重构 ChainCondition
- 优化：chat 时当大语言模型发生错误时抛出异常，之前返回 null
- 优化：重构 DocumentParser
- 优化：Parameter 支持子参数的配置能力
- 修复：Milvus 向量数据库当传入 number 类型是出错的问题
- 测试：添加对 LoopChain 的测试
- 测试：添加文使用 openai 兼容 api 对 Ollama 对接的测试




## v1.0.0-beta.7 20240705
- feat: add image models support
- feat: add SimpleTokenizeSplitter
- feat: add OmniParseDocumentParser
- feat: add openai，stability AI and gitee-sd3 AI support
- feat: add moonshot support
- feat: add chain dsl support
- refactor: optimize chatModel clients
- refactor: optimize SparkLLM
- refactor: optimize slf4j dependencies
- refactor: optimize Agent define
- refactor: optimize chain
- test: add .pdf and .doc parse test
- test: add SimpleDocumentSplitterTest.java

---
- 新增：新增图片模型的支持
- 新增：新增 SimpleTokenizeSplitter 分割器
- 新增：新增 OmniParseDocumentParser 文档解析器
- 新增：新增 openai、stability ai 以及 gitee ai 对图片生成的支持
- 新增：新增月之暗面的支持
- 优化：优化  chatModel 客户端的细节
- 优化：优化星火大模型的细节
- 优化：优化 slf4j 依赖的细节
- 优化：优化 Agent 和 Chain 的定义细节
- 测试：添加 .pdf 和 .doc 的解析测试
- 测试：添加文档分割器的测试
- 测试：添加 token 文档分割器的测试



## v1.0.0-beta.5 20240617
- feat: add ImagePrompt to send image to LLM
- feat: chatOptions add topP/topK and stop config
- refactor: rename TextMessage.java to AbstractTextMessage.java
- refactor: refactor chatModel methods
- refactor: refactor FunctionMessageResponse.java
- refactor: optimize HttpClient.java And SseClient.java
- fix: fix tool calling error in QwenLLM
- test: add chat with image test


---
- 新增：新增 ImagePrompt 用于发送图片对话的场景
- 新增：对话模型下的 ChatOptions 添加 topK 和 topP 配置的支持
- 优化：重命名 TextMessage 为 AbstractTextMessage
- 优化：重构 LLM 的方法定义，使之更加简单易用
- 优化：优化 HttpClient.java 和 SseClient.java 的相关代码
- 修复：通义千问 QwenLLM 在 tool calling 下无法正常调用的问题
- 测试：添加发送图片相关的测试内容





## v1.0.0-beta.4 20240531
- feat: OpenAILlm support embedding model config
- feat: add get dimensions method in EmbeddingModel
- feat: SparkLlm support embedding
- feat: optimize MilvusVectorStore
- feat: MilvusVectorStore add username and password config
- refactor: optimize HttpClient.java
- refactor: optimize AliyunVectorStore
- refactor: update StoreOptions to extends Metadata
- refactor: optimize StoreResult and Metadata
- fix: fix AIMessage tokens parse


---
- 新增：OpenAILlm 添加自定义 embedding 模型的支持
- 新增：EmbeddingModel 添加获取向量维度的支持
- 新增：SparkLlm 星火大模型添加对 embedding 的支持
- 新增：添加 Milvus 向量数据库的支持
- 优化：优化 HttpClient 的代码
- 优化：优化 AliyunVectorStore 的代码
- 优化：优化 StoreOptions 和 Metadata 的代码
- 修复：AIMessage 的 tokens 消耗解析不正确的问题




## v1.0.0-beta.3 20240516
- feat：add "description" to agent for automatic arrangement by LLM
- feat: StoreResult can return ids if document store success
- feat: StoreOptions support set multi partitionNames
- feat: add DocumentIdGenerator for Document and Store
- feat: add ChainException for Chain.executeForResult
- refactor: rename "SimplePrompt" to "TextPrompt"

---
- 新增：为 Agent 添加 description 属性，方便用于 AI 自动编排的场景
- 新增：Agent 添加对 outputDefs 的定义支持
- 新增：添加 DocumentIdGenerator 用于在对文档存储时自动生成 id 的功能
- 新增：StoreOptions 添加多个 partitionName 配置的支持
- 新增：当 Document 保存成功时，自动返回保存的 id
- 优化：Chain.executeForResult 会抛出异常 ChainException
- 修复：ChatGLM 的 Chat JSON 解析错误的问题
- 测试：优化 SparkLlmTest 的测试代码
- 文档：完善基础文档
