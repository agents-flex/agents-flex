# Agents-Flex ChangeLog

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
- fix(websearch): Brave HTTP 错误时抛出 SearchException 而非静默返回空结果
- fix(websearch): Tavily HTTP 错误时抛出 SearchException 而非静默返回空结果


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
- fix(文档提取): 修复文件名清理和HTML标题转换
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


## v2.1.7 20260608
- docs(wiki): expand documentation with tree structure support
- feat(wiki): add hierarchical structure support for wiki content
- refactor(search): replace empty list returns with proper exception handling
- docs(websearch): enhance documentation with detailed architecture and examples
- test(websearch): switch from Bocha to Baidu Qianfan search provider
- refactor(websearch): simplify search result processing in WebSearchTool
- feat(baidu): add Baidu Qianfan Search Provider implementation
- refactor(tools): make ToolExecutor interceptors immutable and improve initialization


## v2.1.6 20260605
- feat(chat): add conversation and account context identifiers
- feat(chat): enable context attribute inheritance in continuous conversations
- feat(chat): add context attributes support for chat operations


## v2.1.5 20260603
- docs(website): update documentation with new features and WebSearch support
- docs(chat): add WebSearch documentation
- chore(demos): update websearch demo version to use revision property
- feat(demos): add websearch demo module
- feat(websearch): add comprehensive web search functionality with multiple provider support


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


## v2.1.3 20260526
- feat(test): add Bailian search integration and provider tool enhancements
- feat(chat): add provider tool support and enhance tool serialization
- refactor(tool): update MethodTool parameter resolution and add override annotation
- refactor(docs): update document module documentation structure
- refactor(OpenAIChatRequestSpecBuilder): update tool choice condition logic
- fix(chat): handle null responses and improve content extraction logic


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
- feat: 优化搜索结构与最终document生成路径


## v2.1.1 20260426
- refactor(bom): update dependency management structure
- feat(dependencies): add tool and search engine dependencies
- refactor(parser): replace direct JSON path evaluation with JSON utility methods
- fix: The issue of unassigned scores returned by the ES search engine


## v2.1.0 20260422
- refactor(chat): rename needReasoningContentForToolMessage to preserveThinkingEnable
- feat(wiki): add method to build XML representation of wikis
- feat(wiki): add wiki module with Wiki entity and tool integration
- refactor(skills): simplify stream mapping in SkillsTool


## v2.0.9 20260417
- feat(chat): add weather tool integration with location parameter enhancement
- refactor(tool): refactor method tool parameter handling with improved array and object type support
- feat(milvus): add configurable primary key type support
- refactor(store): change document store methods visibility to protected
- fix(milvus): correct primary key type handling in vector store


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


## v2.0.7 20260330
- feat(milvus): add support for custom extension fields in vector store
- refactor(milvus): rename dimension field to defaultDimension for clarity
- feat(milvus): add expression adaptor support for vector store filtering
- refactor(milvus): improve search request building and add comprehensive tests
- fix(milvus): correct partition names condition check in search builder
- chore(deps): update milvus-sdk-java dependency version
- refactor(milvus): rename collectionName to defaultCollectionName and update method signatures
- refactor(store): remove partition names from SearchWrapper


## v2.0.6 20260325
- fix(chat): handle null metadata in ChatOptions builder
- refactor(core): replace addMetadata with putMetadata in document operations
- feat(chat): add metadata support to ChatOptions
- refactor(config): update package structure and configuration imports
- refactor(model): move chat model classes from llm package to model.chat package
- refactor(chat): extend ChatOptions from Metadata class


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


## v2.0.4 20260312
- feat(text2sql): optimize table building logic for JDBC data sources
- refactor(core): optimize OpenAI chat message serializer parameter handling
- feat(openai): add location-based weather tool functionality
- feat(tools): enhance method tool parameter handling with JSON Schema mapping
- feat(tool): enhance MethodTool with proper JSON Schema type mapping
- fixed: es search bug, by nottyjay 2026/3/10 13:52
- fixed: chromadb bug, by nottyjay 2026/3/10 11:57


## v2.0.3 20260306
- feat: Search engines support element data filtering
- feat(parser): Support latest vllm output format with multiple possible reasoning field names


## v2.0.2 20260304
- feat(file2text): add encoding detection utility for file extraction
- fix(template): update ChartConfigTool markdown template format
- feat(text2sql): add chart configuration tool for data visualization
- refactor(text2sql): enhance tool descriptions and parameter validation for SQL query tools
- refactor(core): simplify tool calls check in AiMessageResponse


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
