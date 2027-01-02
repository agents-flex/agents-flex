<h4 align="right"><a href="./readme.md">English</a> | <a href="./readme_zh.md">简体中文</a> | <strong>繁體中文</strong></h4>

<p align="center">
  <img src="./docs/assets/images/banner-v2.png" alt="Agents-Flex 橫幅"/>
</p>

# Agents-Flex

Agents-Flex 是一套輕量級的 Java AI 應用程式開發框架。你可以依專案需求選用大型語言模型（LLM）、工具呼叫、代理程式（Agent）、檢索增強生成（RAG）、向量儲存、嵌入、影像生成、音訊、MCP、Skills 與 Text2SQL 等模組，自行搭配執行環境與應用程式框架。

常見用途包括智慧客服、企業知識庫、以自然語言分析資料、代理程式工作流程、模型閘道、辦公室自動化，以及可透過外掛擴充工具或同時串接多家模型供應商的 Java 服務。

## 主要特色

- 核心模組支援 Java 8 以上版本，可搭配純 Java、Spring Boot 或其他 JVM 技術使用。
- 透過 `ChatModel`、`EmbeddingModel`、`ImageModel`、`RerankModel` 等共用介面切換模型供應商。
- 一般對話和串流輸出共用提示詞、選項、攔截器與上下文。
- 可掃描註解或以程式碼建立工具，執行工具後將結果傳回模型，並追蹤各工具的執行狀況。
- 代理程式可從快照復原，支援工具審核、版本檢查、持久化、中介軟體與事件串流。
- RAG 模組涵蓋文件解析、切分、向量嵌入、儲存、檢索與重新排序。
- 內建模型路由、重試、負載平衡、斷路器、OpenTelemetry 追蹤與 Text2SQL 安全檢查。

## 模組一覽

| 模組 | 說明 |
| --- | --- |
| `agents-flex-core` | 對話、提示詞、訊息、工具、記憶、文件、儲存與可觀測性的核心介面 |
| `agents-flex-async-task` | 追蹤及排程先提交再輪詢的非同步工作 |
| `agents-flex-async-task-store` | 以 JDBC 或 Redis 儲存工作狀態、排程索引及工作節點的租約 |
| `agents-flex-doc-extractor` | 從 PDF、Office、HTML、電子郵件、壓縮檔、串流與網址擷取 Markdown 格式的內容 |
| `agents-flex-agent` | 代理程式的執行狀態、快照復原、版本比對及交換（CAS）、審核、中介軟體與事件 |
| `agents-flex-agent-store` | 透過 JDBC 或 Redis 儲存代理程式的執行紀錄、命令、事件與產出檔案 |
| `agents-flex-observability` | 將 OpenTelemetry 追蹤區段與指標匯出至 JDBC 資料庫 |
| `agents-flex-chat` | 串接相容於 OpenAI 的 API、Qwen、Ollama、DeepSeek、LiteLLM、llmman 與 AI API (aiapi.network) |
| `agents-flex-embedding` | 串接 OpenAI、Ollama 與 Qwen 的嵌入模型 |
| `agents-flex-image` | 串接 OpenAI、Gemini、Qwen、阿里雲、Gitee、千帆、SiliconFlow、Stability、騰訊雲與火山引擎的影像模型 |
| `agents-flex-video` | 透過阿里雲百鍊、火山方舟和 loopling 非同步產生及編輯影片 |
| `agents-flex-3d` | 透過阿里雲百鍊 Tripo、火山方舟 Seed3D、Meshy 和騰訊 TokenHub 非同步產生 3D 模型 |
| `agents-flex-audio` | 串接阿里雲、騰訊雲、火山引擎和 Telnyx 的語音辨識與語音合成服務 |
| `agents-flex-ocr` | 串接百度智慧雲、Gitee AI 與 MinerU 的光學字元辨識服務 |
| `agents-flex-store` | 向量儲存支援 Redis、Qdrant、Chroma、Pgvector、MariaDB、Milvus、OpenSearch、Elasticsearch、阿里雲與騰訊雲 |
| `agents-flex-graph` | 可攜式圖形 SDK、Neo4j 與 Nebula 後端、知識擷取及漸進式查詢工具 |
| `agents-flex-search-engine` | 整合 Lucene、Elasticsearch 及搜尋服務介面 |
| `agents-flex-rerank` | 內建重新排序模型，另支援 Gitee Rerank |
| `agents-flex-tool` | 檔案系統、Shell、Grep、Glob、WebFetch、Python 與 JavaScript 工具 |
| `agents-flex-toolsearch` | 使用記憶體或自訂搜尋服務，逐步找出適用的工具 |
| `agents-flex-mcp` | 將遠端 MCP 工具轉換為 Agents-Flex 的 `Tool` 執行個體 |
| `agents-flex-skills` | 按需從檔案系統載入 Skills |
| `agents-flex-skills-artifact` | 以檔案系統或物件儲存服務管理不同版本的 Skill 套件 |
| `agents-flex-skills-sandbox` | 整合沙箱環境，隔離執行 Skills |
| `agents-flex-skills-open-sandbox` | 在 OpenSandbox 內執行 Skills |
| `agents-flex-skills-aio-sandbox` | 透過 AIO Sandbox 服務執行 Skills |
| `agents-flex-subagent` | 定義子代理程式、執行背景工作及取得結果 |
| `agents-flex-text2sql` | 以自然語言分析資料，按需提供資料表結構，支援唯讀 SQL 檢查和攔截器鏈 |
| `agents-flex-websearch` | 串接 Brave、博查、百度千帆及自訂網路搜尋服務 |
| `agents-flex-wiki` | 將知識整理成階層式 Wiki，依路徑逐層讀取內容 |
| `agents-flex-spring-boot-starter` | 自動設定 Spring Boot 常用的模型及向量儲存服務 |
| `demos` | 範例專案 |

## 環境需求

- 大多數模組需要 JDK 8 以上版本
- `agents-flex-mcp` 需要 JDK 17 以上版本
- 使用 Maven 建置專案

專案版本由根目錄 `pom.xml` 的 `revision` 屬性指定，目前為 `2.3.6`。

## 安裝

純 Java 專案可加入整合套件。

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-bom</artifactId>
    <version>2.3.6</version>
</dependency>
```

Spring Boot 專案可使用下列 Starter。

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-spring-boot-starter</artifactId>
    <version>2.3.6</version>
</dependency>
```

也可以只加入需要的模組。

```xml
<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-chat-openai</artifactId>
    <version>2.3.6</version>
</dependency>

<dependency>
    <groupId>com.agentsflex</groupId>
    <artifactId>agents-flex-store-redis</artifactId>
    <version>2.3.6</version>
</dependency>
```

## 快速上手

以下範例使用相容於 OpenAI 的 API。請依模型服務的設定替換 `endpoint`、`model` 和 `apiKey`。

```java
import com.agentsflex.core.model.chat.ChatModel;
import com.agentsflex.model.chat.openai.OpenAIChatConfig;

public class ChatDemo {
    public static void main(String[] args) {
        ChatModel chatModel = OpenAIChatConfig.builder()
            .endpoint("https://ai.gitee.com")
            .provider("GiteeAI")
            .model("Qwen3-32B")
            .apiKey(System.getenv("GITEE_API_KEY"))
            .buildModel();

        String reply = chatModel.chat("Introduce Agents-Flex in one sentence.");
        System.out.println(reply);
    }
}
```

若要逐段接收回應，請使用串流輸出。

```java
import com.agentsflex.core.model.chat.StreamResponseListener;
import com.agentsflex.core.model.chat.response.AiMessageResponse;
import com.agentsflex.core.model.client.StreamContext;

chatModel.chatStream("Explain the Chain of Responsibility pattern in Java.", new StreamResponseListener() {
    @Override
    public void onMessage(StreamContext context, AiMessageResponse response) {
        System.out.print(response.getMessage().getContent());
    }
});
```

## 工具呼叫

在方法上加上註解，即可讓模型將它當作工具使用。

```java
import com.agentsflex.core.model.chat.tool.annotation.ToolDef;
import com.agentsflex.core.model.chat.tool.annotation.ToolParam;

public class WeatherTools {
    @ToolDef(name = "get_weather", description = "Query the weather for a given city")
    public static String getWeather(
        @ToolParam(name = "city", description = "City name", required = true) String city
    ) {
        return city + ": sunny";
    }
}
```

將工具註冊到提示詞後，模型就能視需要呼叫該工具。

```java
import com.agentsflex.core.model.chat.response.AiMessageResponse;
import com.agentsflex.core.prompt.SimplePrompt;

SimplePrompt prompt = new SimplePrompt("What is the weather in Beijing today?");
prompt.addToolsFromClass(WeatherTools.class);

AiMessageResponse response = chatModel.chat(prompt);
if (response.hasToolCalls()) {
    prompt.setToolMessages(response.executeToolCallsAndGetToolMessages());
    System.out.println(chatModel.chat(prompt).getMessage().getContent());
}
```

如果工具來自執行階段的設定、外掛系統或工作流程節點，也可以用 `Tool.builder()` 動態建立。

工具數量較多時，可以用 `ToolGroup` 分組。只有最新一則使用者訊息符合條件時，請求才會帶入該組工具和系統指令。

```java
ToolGroup weatherGroup = ToolGroup.builder("weather")
    .addTools(ToolScanner.scan(WeatherTools.class))
    .systemPrompt("Always use a weather tool for live weather questions.")
    .matcher(ToolGroupMatchers.promptContains("weather", "temperature", "rain"))
    .build();

MemoryPrompt prompt = new MemoryPrompt();
prompt.addToolGroup(weatherGroup);
prompt.addUserMessage("Will it rain in Beijing today?");
chatModel.chat(prompt);
```

一個提示詞可包含多個群組。每次請求都會重新比對最新訊息，避免沿用上一輪選取的工具。除了 `promptContains` 和 `promptMatches`，也可以透過 `matcher(context -> ...)` 自訂比對方式。

所有攔截器執行到鏈尾後才會組合請求內容。因此，在呼叫 `chain.proceed()` 前修改 Prompt 或 ChatOptions，變更就會反映在送出的請求中。

```java
ChatInterceptor interceptor = new ChatInterceptor() {
    @Override
    public AiMessageResponse intercept(BaseChatModel<?> model, ChatContext context, SyncChain chain) {
        context.getOptions().setTemperature(0.2f);
        context.setPrompt(new SimplePrompt("rewritten prompt"));
        context.getRequestSpec().addHeader("X-Tenant", "tenant-1");
        return chain.proceed(model, context);
    }
};
```

`ChatRequestSpec` 只包含網址、標頭和重試設定。請透過 Prompt 和 ChatOptions 調整請求內容，無須直接改寫 JSON。

每次請求也可以依條件啟用攔截器。輪到該攔截器時才會進行比對，因此能讀到前面攔截器所做的修改。

```java
chatModel.addInterceptorRegistration(
    ChatInterceptorRegistration.builder("premium-audit", new AuditChatInterceptor())
        .matcher(context -> "premium".equals(context.getAttribute("plan")))
        .order(ChatInterceptorOrders.DEFAULT)
        .build()
);
```

使用 `GlobalChatInterceptors.addRegistration(...)` 可讓後續建立的對話模型共用條件式攔截器。既有的 `addInterceptor(...)` 仍可使用，註冊的攔截器會套用到每次請求。

每次請求均依 `order` 由小到大執行，相同數值則依註冊順序執行。預設值為可觀測性 `-1000`、一般攔截器 `0`、工具群組解析等請求準備作業 `1000`。應用程式可指定任何整數以調整執行順序。

## 代理程式與工具協作

Agents-Flex 提供可搭配使用的代理程式執行環境和通用工具。

- `AgentRunner` 負責推進單一 AgentTurn，支援工具呼叫、審核、暫停、恢復及儲存執行狀態。
- `SubagentTools` 可獨立執行背景工作並取得輸出。
- `SkillsTool` 讀取本機 Skills 目錄，按需載入特定任務的指令和資源。
- `McpClientManager` 連線至 MCP 伺服器，將遠端工具封裝成 `Tool` 執行個體。

這些功能共用 `Tool`、`Prompt` 和 `ChatModel` 介面，方便組合與替換。

## RAG 與知識庫

不同模組分別負責以下工作。

- 文件模型包含 `Document`、`VectorData` 與 `Metadata`。
- 文字處理涵蓋載入、解析、切分及內容擷取。
- 向量化可使用 OpenAI、Ollama 與 Qwen 的嵌入模型。
- 向量儲存可選用 Redis、Qdrant、Chroma、Pgvector、MariaDB、Milvus、OpenSearch、Elasticsearch 等。
- 檢索可使用 `SearchWrapper`、`DocumentStore` 和 `VectorStore`。
- 重新排序模型可依關聯性調整搜尋結果。

典型流程是先載入並切分文件，產生嵌入向量後寫入向量資料庫。收到使用者的問題時，先找出相關段落，再交給對話模型產生答案。

## LLM Wiki

LLM Wiki 將知識整理成樹狀結構。每頁都有路徑、標題、摘要、內文與子頁面。代理程式先瀏覽摘要，再視需要呼叫工具讀取子頁面，減少一次送進模型的文字量。

`agents-flex-wiki` 提供 `Wiki`、`WikiProvider` 和 `WikiTool`。`WikiTool` 可列出根節點或目前頁面的子頁面，並以 `get_wiki_content(path)` 讀取指定內容。這種方式適合章節分明的文件，也可搭配傳統 RAG、網路搜尋和 Skills。

## MCP、Skills 與 Text2SQL

`agents-flex-mcp` 支援 `stdio`、`http-sse` 和 `http-stream`，可從 `mcp-servers.json` 載入服務，並將 MCP 工具轉換為 Agents-Flex 工具。

`agents-flex-skills` 可從檔案系統載入 Skills，適合封裝程式碼審查、文件產生、檔案處理與本機知識檢索等重複性工作。

`agents-flex-text2sql` 提供列出資料來源、檢視資料表結構與執行 SQL 的工具，內建唯讀 SQL 檢查、參數化查詢限制、`LIMIT` 控制、租戶隔離及稽核擴充點。

## 模型路由與可觀測性

你可以把多個模型執行個體組合成 `RoutedChatModel` 或 `RoutedEmbeddingModel`，並使用以下功能。

- 優先分配給進行中請求最少的模型
- 加權隨機負載平衡
- 依標籤路由
- 自動重試
- 斷路器與半開狀態復原
- 執行階段指標

框架透過 OpenTelemetry 收集追蹤資料與指標。你可以用系統屬性切換記錄檔、OTLP 或自訂匯出方式。

```bash
-Dagentsflex.otel.enabled=true
-Dagentsflex.otel.exporter.type=otlp
-Dagentsflex.otel.metric.export.interval=30
```

## Spring Boot

`agents-flex-spring-boot-starter` 可自動設定以下服務。

- 對話模型支援 OpenAI、Qwen、Ollama 與 DeepSeek。
- 儲存服務支援阿里雲、Chroma、Elasticsearch、OpenSearch 與騰訊雲。

透過 Starter 即可將模型和向量儲存整合到既有的 Spring Boot 服務中。

## 專案目錄

```text
agents-flex-core/
agents-flex-async-task/
agents-flex-async-task-store/
agents-flex-doc-extractor/
agents-flex-agent/
agents-flex-agent-store/
agents-flex-observability/
agents-flex-chat/
agents-flex-embedding/
agents-flex-image/
agents-flex-video/
agents-flex-3d/                   3D 模型適配
agents-flex-audio/
agents-flex-ocr/
agents-flex-store/
agents-flex-graph/
agents-flex-search-engine/
agents-flex-tool/
agents-flex-toolsearch/
agents-flex-mcp/
agents-flex-skills/
agents-flex-skills-artifact/
agents-flex-skills-sandbox/
├── agents-flex-skills-open-sandbox/
└── agents-flex-skills-aio-sandbox/
agents-flex-subagent/
agents-flex-text2sql/
agents-flex-websearch/
agents-flex-spring-boot-starter/
demos/
docs/
```

## 在本機建置

```bash
mvn clean install
```

若只要建置或測試單一模組及其相依模組，可執行以下指令。

```bash
mvn -pl agents-flex-chat/agents-flex-chat-openai -am test
```

## 文件

- 簡體中文文件首頁 `docs/zh/index.md`
- 英文文件首頁 `docs/en/index.md`
- 快速上手 `docs/zh/chat/getting-started.md`
- Maven 相依套件 `docs/zh/intro/maven.md`
- MCP `docs/zh/chat/mcp.md`
- Skills `docs/zh/chat/skills.md`
- Subagent `docs/zh/chat/subagent.md`
- Text2SQL `docs/zh/chat/text2sql.md`
- WebSearch `docs/zh/chat/websearch.md`

## 授權條款

Agents-Flex 採用 Apache License 2.0 開放原始碼，詳情請參閱 [LICENSE](LICENSE)。

## 貢獻者


<img src="https://contrib.rocks/image?repo=agents-flex/agents-flex" />
