package com.agentsflex.demo.floo;

import com.agentsflex.core.model.chat.tool.Tool;
import com.agentsflex.mcp.client.McpClientManager;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;

/**
 * Connects to Floo's remote MCP server and discovers its tools.
 *
 * <p>Floo (https://getfloo.com) builds and runs production web apps with your
 * agent: hosting, Postgres, auth, scheduled jobs and storage, managed through
 * MCP. Its MCP server is remote (Streamable HTTP) at
 * https://api.getfloo.com/mcp and authenticates with a Floo API key sent as
 * an {@code Authorization: Bearer} header.
 *
 * <p>Run with JDK 17+ and a Floo API key in the environment:
 *
 * <pre>
 * export FLOO_KEY="your-floo-api-key"
 * mvn -f demos/floo-mcp-demo/pom.xml exec:java
 * </pre>
 *
 * The demo registers Floo with {@link McpClientManager#registerFromJson},
 * lists the tools the server exposes (list_orgs, list_apps, create_app,
 * plan_deploy, get_logs, set_env_var, and more), wraps {@code list_orgs} as
 * an Agents-Flex {@link Tool} that can be added to a Prompt, and calls it.
 * Note: header values in mcp-servers.json are sent as-is and placeholders are
 * not expanded, so the key is read from the environment and the JSON config
 * is built in code, as the MCP docs recommend for remote credentials.
 */
public class FlooMcpDemoMain {

    private static final String FLOO_MCP_URL = "https://api.getfloo.com/mcp";

    public static void main(String[] args) {
        String flooKey = System.getenv("FLOO_KEY");
        if (flooKey == null || flooKey.isBlank()) {
            System.err.println("FLOO_KEY is not set. Export your Floo API key first:");
            System.err.println("  export FLOO_KEY=\"your-floo-api-key\"");
            return;
        }

        String configJson = """
            {
              "mcpServers": {
                "floo": {
                  "transport": "http-stream",
                  "url": "%s",
                  "headers": {"Authorization": "Bearer %s"}
                }
              }
            }
            """.formatted(FLOO_MCP_URL, escapeJson(flooKey));

        try (McpClientManager manager = McpClientManager.getInstance()) {
            manager.registerFromJson(configJson);

            McpSyncClient client = manager.getMcpClient("floo");
            McpSchema.ListToolsResult listToolsResult = client.listTools();
            System.out.println("Floo tools (" + listToolsResult.tools().size() + "):");
            for (McpSchema.Tool tool : listToolsResult.tools()) {
                System.out.println("  - " + tool.name() + ": " + tool.description());
            }

            // The same tool as an Agents-Flex Tool, ready for Prompt.addTool(...).
            Tool listOrgs = manager.getMcpTool("floo", "list_orgs");
            if (listOrgs == null) {
                throw new IllegalStateException("MCP tool not found: list_orgs");
            }
            System.out.println("Wrapped as Agents-Flex Tool: " + listOrgs.getName());

            McpSchema.CallToolResult result =
                client.callTool(new McpSchema.CallToolRequest("list_orgs", Map.of()));
            System.out.println("list_orgs result: " + result.content());
        }
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
