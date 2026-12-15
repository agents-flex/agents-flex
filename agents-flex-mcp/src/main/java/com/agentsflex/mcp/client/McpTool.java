/*
 *  Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 *  <p>
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *  <p>
 *  http://www.apache.org/licenses/LICENSE-2.0
 *  <p>
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.agentsflex.mcp.client;

import com.agentsflex.core.model.chat.tool.Parameter;
import com.agentsflex.core.model.chat.tool.Tool;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class McpTool implements Tool {

    final McpSyncClient mcpClient;
    final McpSchema.Tool mcpOriginalTool;

    public McpTool(McpSyncClient mcpClient, McpSchema.Tool mcpOriginalTool) {
        this.mcpClient = mcpClient;
        this.mcpOriginalTool = mcpOriginalTool;
    }

    @Override
    public String getName() {
        return mcpOriginalTool.name();
    }

    @Override
    public String getDescription() {
        return mcpOriginalTool.description();
    }

    @Override
    public Parameter[] getParameters() {
        Map<String, Object> inputSchema = mcpOriginalTool.inputSchema();
        if (inputSchema == null) {
            return new Parameter[0];
        }

        @SuppressWarnings("unchecked") Map<String, Object> properties = (Map<String, Object>) inputSchema.get("properties");
        if (properties == null || properties.isEmpty()) {
            return new Parameter[0];
        }

        @SuppressWarnings("unchecked") List<String> required = (List<String>) inputSchema.get("required");
        if (required == null) required = Collections.emptyList();

        Parameter[] parameters = new Parameter[properties.size()];
        int i = 0;
        for (Map.Entry<String, Object> entry : properties.entrySet()) {
            Parameter parameter = new Parameter();
            parameter.setName(entry.getKey());

            //"type" -> "number"
            //"minimum" -> {Integer@3634} 1
            //"maximum" -> {Integer@3636} 10
            //"default" -> {Integer@3638} 3
            //"description" -> "Number of resource links to return (1-10)"
            //"enum" -> {ArrayList@3858}  size = 3
            // key = "enum"
            // value = {ArrayList@3858}  size = 3
            //  0 = "error"
            //  1 = "success"
            //  2 = "debug"
            //"additionalProperties" -> {LinkedHashMap@3759}  size = 3
            // key = "additionalProperties"
            // value = {LinkedHashMap@3759}  size = 3
            //  "type" -> "string"
            //  "format" -> "uri"
            //  "description" -> "URL of the file to include in the zip"
            @SuppressWarnings("unchecked") Map<String, Object> entryValue = (Map<String, Object>) entry.getValue();

            parameter.setType(readType(entryValue));
            parameter.setDescription((String) entryValue.get("description"));
            parameter.setDefaultValue(entryValue.get("default"));

            if (required.contains(entry.getKey())) {
                parameter.setRequired(true);
            }

            parameter.setEnums(readEnums(entryValue.get("enum")));

            parameters[i++] = parameter;
        }

        return parameters;
    }

    /**
     * 读取声明中的 {@code type}。
     *
     * <p>JSON Schema 允许把 {@code type} 写成数组表示联合类型，例如
     * {@code ["string", "null"]}。{@link Parameter} 只表达单一类型，这里取第一个具体类型，
     * {@code "null"} 分支忽略；只有 {@code "null"} 时返回 {@code null}。</p>
     */
    private static String readType(Map<String, Object> schema) {
        Object value = schema.get("type");
        if (value instanceof Collection<?>) {
            for (Object candidate : (Collection<?>) value) {
                if (candidate != null && !"null".equals(String.valueOf(candidate))) {
                    return String.valueOf(candidate);
                }
            }
            return null;
        }
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 读取声明中的 {@code enum}。
     *
     * <p>枚举值不限于字符串，{@code {"type": "integer", "enum": [1, 2, 3]}} 同样合法，
     * 而 {@link Parameter} 只保存字符串，因此统一转成字符串。</p>
     */
    private static String[] readEnums(Object value) {
        if (!(value instanceof Collection<?>)) {
            return null;
        }
        Collection<?> values = (Collection<?>) value;
        String[] enums = new String[values.size()];
        int index = 0;
        for (Object element : values) {
            enums[index++] = element == null ? null : String.valueOf(element);
        }
        return enums;
    }

    @Override
    public Object invoke(Map<String, Object> argsMap) {
        McpSchema.CallToolResult callToolResult;
        try {
            callToolResult = mcpClient.callTool(new McpSchema.CallToolRequest(mcpOriginalTool.name(), argsMap));
        } catch (Exception e) {
            throw new McpCallException("MCP Tool call exception, tool name: " + mcpOriginalTool.name(), e);
        }

        if (callToolResult == null) {
            return null;
        }

        if (Boolean.TRUE.equals(callToolResult.isError())) {
            throw new McpCallException("MCP Tool call exception, tool name: " + mcpOriginalTool.name()
                + ", info: " + extractErrorInfo(callToolResult));
        }

        List<McpSchema.Content> content = callToolResult.content();
        if (content == null || content.isEmpty()) {
            return callToolResult.structuredContent();
        }

        if (content.size() == 1 && content.get(0) instanceof McpSchema.TextContent) {
            return ((McpSchema.TextContent) content.get(0)).text();
        }

        return content;
    }

    /**
     * 提取工具报错详情。
     *
     * <p>MCP 工具返回 {@code isError=true} 时，错误信息通常放在 {@code content} 的
     * {@link McpSchema.TextContent} 中，而 {@code structuredContent} 往往为 {@code null}。
     * 优先保留已提供的 {@code structuredContent}，为空时回退到 {@code content} 文本。</p>
     */
    private static Object extractErrorInfo(McpSchema.CallToolResult result) {
        if (result.structuredContent() != null) {
            return result.structuredContent();
        }
        List<McpSchema.Content> content = result.content();
        if (content == null || content.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (McpSchema.Content item : content) {
            if (item == null) {
                continue;
            }
            String part = item instanceof McpSchema.TextContent
                ? ((McpSchema.TextContent) item).text()
                : String.valueOf(item);
            if (part != null) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(part);
            }
        }
        return sb.length() > 0 ? sb.toString() : null;
    }
}
