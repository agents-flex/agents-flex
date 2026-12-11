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

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.json.TypeRef;
import io.modelcontextprotocol.spec.McpClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies {@link McpTool#invoke(Map)} error reporting and result extraction
 * through a real {@link McpSyncClient} backed by an in-memory {@link McpClientTransport}.
 */
class McpToolInvokeTest {

    @Test
    @DisplayName("isError with TextContent includes the text error message instead of null")
    void errorResultUsesTextContentWhenStructuredContentIsAbsent() {
        McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
            .addTextContent("Invalid city: Atlantis")
            .isError(true)
            .build();

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);
            McpCallException exception = assertThrows(McpCallException.class, () -> tool.invoke(Map.of("city", "Atlantis")));

            assertTrue(exception.getMessage().contains("weather"), exception.getMessage());
            assertTrue(exception.getMessage().contains("Invalid city: Atlantis"), exception.getMessage());
        }
    }

    @Test
    @DisplayName("isError with multiple TextContent blocks joins them into the exception message")
    void errorResultJoinsMultipleTextContentBlocks() {
        McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
            .addTextContent("Validation failed")
            .addTextContent("city must not be blank")
            .isError(true)
            .build();

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);
            McpCallException exception = assertThrows(McpCallException.class, () -> tool.invoke(Collections.emptyMap()));

            assertTrue(exception.getMessage().contains("Validation failed\ncity must not be blank"), exception.getMessage());
        }
    }

    @Test
    @DisplayName("isError with structuredContent keeps structured error detail")
    void errorResultPreservesStructuredContent() {
        Map<String, Object> errorPayload = Map.of("code", "INVALID_ARG", "field", "city");
        McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
            .structuredContent(errorPayload)
            .isError(true)
            .build();

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);
            McpCallException exception = assertThrows(McpCallException.class, () -> tool.invoke(Collections.emptyMap()));

            assertTrue(exception.getMessage().contains("INVALID_ARG"), exception.getMessage());
            assertTrue(exception.getMessage().contains("city"), exception.getMessage());
        }
    }

    @Test
    @DisplayName("isError with empty content and null structuredContent still throws McpCallException")
    void errorResultWithEmptyPayloadStillThrows() {
        McpSchema.CallToolResult result = new McpSchema.CallToolResult(Collections.emptyList(), true, null, null);

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);
            McpCallException exception = assertThrows(McpCallException.class, () -> tool.invoke(Collections.emptyMap()));

            assertTrue(exception.getMessage().contains("weather"), exception.getMessage());
        }
    }

    @Test
    @DisplayName("structuredContent is returned when content list is empty")
    void structuredContentReturnedWhenContentIsEmpty() {
        Map<String, Object> payload = Map.of("temperature", 22, "unit", "C");
        McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
            .structuredContent(payload)
            .build();

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);

            assertEquals(payload, tool.invoke(Map.of("city", "Hefei")));
        }
    }

    @Test
    @DisplayName("single TextContent still returns its text")
    void singleTextContentReturnsPlainText() {
        McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
            .addTextContent("Sunny, 22C")
            .build();

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);

            assertEquals("Sunny, 22C", tool.invoke(Map.of("city", "Hefei")));
        }
    }

    @Test
    @DisplayName("multiple content blocks still return the raw content list")
    void multipleContentBlocksReturnContentList() {
        McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
            .addTextContent("part 1")
            .addTextContent("part 2")
            .build();

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);

            assertEquals(result.content(), tool.invoke(Collections.emptyMap()));
        }
    }

    @Test
    @DisplayName("empty result without content or structuredContent returns null")
    void emptyResultReturnsNull() {
        McpSchema.CallToolResult result = new McpSchema.CallToolResult(Collections.emptyList(), false, null, null);

        try (McpSyncClient client = createClient(result)) {
            McpTool tool = createTool(client);

            assertNull(tool.invoke(Collections.emptyMap()));
        }
    }

    private static McpTool createTool(McpSyncClient client) {
        McpSchema.Tool schemaTool = McpSchema.Tool.builder()
            .name("weather")
            .description("get weather")
            .inputSchema(Map.of("type", "object", "properties", Collections.emptyMap()))
            .build();

        return new McpTool(client, schemaTool);
    }

    private static McpSyncClient createClient(McpSchema.CallToolResult toolResult) {
        McpSyncClient client = McpClient.sync(new InMemoryToolTransport(toolResult)).build();
        client.initialize();
        return client;
    }

    private static final class InMemoryToolTransport implements McpClientTransport {
        private final McpJsonMapper jsonMapper = McpJsonDefaults.getMapper();
        private final McpSchema.CallToolResult toolResult;
        private volatile Function<Mono<McpSchema.JSONRPCMessage>, Mono<McpSchema.JSONRPCMessage>> handler;

        private InMemoryToolTransport(McpSchema.CallToolResult toolResult) {
            this.toolResult = toolResult;
        }

        @Override
        public Mono<Void> connect(Function<Mono<McpSchema.JSONRPCMessage>, Mono<McpSchema.JSONRPCMessage>> handler) {
            this.handler = handler;
            return Mono.empty();
        }

        @Override
        public Mono<Void> closeGracefully() {
            return Mono.empty();
        }

        @Override
        public Mono<Void> sendMessage(McpSchema.JSONRPCMessage message) {
            if (!(message instanceof McpSchema.JSONRPCRequest)) {
                return Mono.empty();
            }
            McpSchema.JSONRPCRequest request = (McpSchema.JSONRPCRequest) message;
            Object responsePayload;
            if (McpSchema.METHOD_INITIALIZE.equals(request.method())) {
                responsePayload = new McpSchema.InitializeResult(
                    protocolVersions().get(0),
                    McpSchema.ServerCapabilities.builder().tools(false).build(),
                    new McpSchema.Implementation("test-server", "1.0.0"),
                    null
                );
            } else if (McpSchema.METHOD_TOOLS_CALL.equals(request.method())) {
                responsePayload = toolResult;
            } else {
                return Mono.empty();
            }
            McpSchema.JSONRPCResponse response = McpSchema.JSONRPCResponse.result(request.id(), responsePayload);
            return handler.apply(Mono.just(response)).then();
        }

        @Override
        public <T> T unmarshalFrom(Object data, TypeRef<T> typeRef) {
            return jsonMapper.convertValue(data, typeRef);
        }
    }
}
