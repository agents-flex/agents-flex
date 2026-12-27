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
package com.agentsflex.rerank;

import com.agentsflex.core.document.Document;
import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.rerank.RerankException;
import com.agentsflex.core.model.rerank.RerankOptions;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class DefaultRerankModelUnitTest {

    @Test
    public void shouldRerankImmutableListWithoutMutatingInputOrder() {
        StubHttpClient http = new StubHttpClient();
        http.response = resultsJson(
            result(2, 0.11f),
            result(0, 0.93f),
            result(1, 0.42f)
        );
        DefaultRerankModel model = model(http);

        List<Document> source = Arrays.asList(
            Document.of("doc-0"),
            Document.of("doc-1"),
            Document.of("doc-2")
        );
        List<Document> documents = Collections.unmodifiableList(source);

        List<Document> ranked = model.rerank("query", documents);

        assertEquals(Arrays.asList("doc-0", "doc-1", "doc-2"), contents(documents));
        assertEquals(Arrays.asList("doc-0", "doc-1", "doc-2"), contents(ranked));
        assertEquals(0.93f, ranked.get(0).getScore(), 0.0001f);
        assertEquals(0.42f, ranked.get(1).getScore(), 0.0001f);
        assertEquals(0.11f, ranked.get(2).getScore(), 0.0001f);
        assertEquals(1, http.calls);
    }

    @Test
    public void shouldReturnOnlyPartialResultsSortedByScore() {
        StubHttpClient http = new StubHttpClient();
        http.response = resultsJson(
            result(3, 0.21f),
            result(1, 0.88f)
        );
        DefaultRerankModel model = model(http);

        Document first = Document.of("doc-0");
        Document second = Document.of("doc-1");
        Document third = Document.of("doc-2");
        Document fourth = Document.of("doc-3");
        List<Document> documents = Arrays.asList(first, second, third, fourth);

        List<Document> ranked = model.rerank("query", documents, RerankOptions.DEFAULT);

        assertEquals(2, ranked.size());
        assertEquals("doc-1", ranked.get(0).getContent());
        assertEquals("doc-3", ranked.get(1).getContent());
        assertEquals(0.88f, ranked.get(0).getScore(), 0.0001f);
        assertEquals(0.21f, ranked.get(1).getScore(), 0.0001f);
        assertNull(first.getScore());
        assertNull(third.getScore());
        assertEquals(Arrays.asList("doc-0", "doc-1", "doc-2", "doc-3"), contents(documents));
    }

    @Test
    public void shouldReturnEmptyListForNullOrEmptyDocumentsWithoutHttpCall() {
        StubHttpClient http = new StubHttpClient();
        DefaultRerankModel model = model(http);

        List<Document> nullResult = model.rerank("query", null, RerankOptions.DEFAULT);
        List<Document> emptyResult = model.rerank("query", Collections.<Document>emptyList(), RerankOptions.DEFAULT);

        assertTrue(nullResult.isEmpty());
        assertTrue(emptyResult.isEmpty());
        assertEquals(0, http.calls);
    }

    @Test
    public void shouldUseConfigModelWhenOptionsAreNull() {
        StubHttpClient http = new StubHttpClient();
        http.response = resultsJson(result(0, 0.5f));
        DefaultRerankModel model = model(http);

        List<Document> ranked = model.rerank("query", Collections.singletonList(Document.of("doc-0")), null);

        assertEquals(1, ranked.size());
        JSONObject payload = JSON.parseObject(http.payload);
        assertEquals("config-rerank-model", payload.getString("model"));
        assertEquals("query", payload.getString("query"));
    }

    @Test
    public void shouldThrowWhenResultIndexIsOutOfBounds() {
        StubHttpClient http = new StubHttpClient();
        http.response = resultsJson(result(4, 0.9f));
        DefaultRerankModel model = model(http);
        List<Document> documents = Arrays.asList(
            Document.of("doc-0"),
            Document.of("doc-1"),
            Document.of("doc-2"),
            Document.of("doc-3")
        );

        try {
            model.rerank("query", documents, RerankOptions.DEFAULT);
            fail("expected RerankException");
        } catch (RerankException e) {
            assertTrue(e.getMessage().contains("out of bounds"));
            assertTrue(e.getMessage().contains("4"));
        }
        assertEquals(Arrays.asList("doc-0", "doc-1", "doc-2", "doc-3"), contents(documents));
    }

    @Test
    public void shouldThrowWhenResultIndexIsMissing() {
        StubHttpClient http = new StubHttpClient();
        http.response = "{\"results\":[{\"relevance_score\":0.9}]}";
        DefaultRerankModel model = model(http);

        try {
            model.rerank("query", Collections.singletonList(Document.of("doc-0")), RerankOptions.DEFAULT);
            fail("expected RerankException");
        } catch (RerankException e) {
            assertTrue(e.getMessage().contains("missing index"));
        }
    }

    @Test
    public void shouldThrowWhenResultIndexIsNegative() {
        StubHttpClient http = new StubHttpClient();
        http.response = resultsJson(result(-1, 0.9f));
        DefaultRerankModel model = model(http);

        try {
            model.rerank("query", Collections.singletonList(Document.of("doc-0")), RerankOptions.DEFAULT);
            fail("expected RerankException");
        } catch (RerankException e) {
            assertTrue(e.getMessage().contains("out of bounds"));
        }
    }

    private static DefaultRerankModel model(StubHttpClient http) {
        DefaultRerankModelConfig config = new DefaultRerankModelConfig();
        config.setEndpoint("https://example.test");
        config.setRequestPath("/v1/rerank");
        config.setModel("config-rerank-model");
        config.setApiKey("test-key");
        DefaultRerankModel model = new DefaultRerankModel(config);
        model.setHttpClient(http);
        return model;
    }

    private static String resultsJson(String... results) {
        StringBuilder builder = new StringBuilder("{\"results\":[");
        for (int i = 0; i < results.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(results[i]);
        }
        builder.append("]}");
        return builder.toString();
    }

    private static String result(int index, float score) {
        return "{\"index\":" + index + ",\"relevance_score\":" + score + "}";
    }

    private static List<String> contents(List<Document> documents) {
        List<String> contents = new ArrayList<>(documents.size());
        for (Document document : documents) {
            contents.add(document.getContent());
        }
        return contents;
    }

    private static class StubHttpClient extends AgentsFlexHttpClient {
        int calls;
        String payload;
        String response = "{\"results\":[]}";

        @Override
        public String post(String url, Map<String, String> headers, String payload) {
            this.calls++;
            this.payload = payload;
            return response;
        }
    }
}
