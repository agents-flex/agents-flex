package com.agentsflex.websearch.automatio;

import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.agentsflex.websearch.WebSearchTool;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class AutomatioSearchProviderTest {

    private static final String EMPTY = "{\"success\":true,\"data\":{\"results\":[]}}";

    @Test
    public void shouldMapRequestAndParseResults() {
        StubInterceptor stub = new StubInterceptor(200, "{\"success\":true,\"data\":{\"query_used\":\"agents flex\","
            + "\"total_results\":4,\"results\":["
            + "{\"title\":\"First\",\"url\":\"https://example.com/one\",\"description\":\"Summary\",\"date\":\"Aug 8, 2026\",\"content\":\"\"},"
            + "{\"title\":\"No url\",\"description\":\"Skipped\"},"
            + "\"not a row\","
            + "{\"title\":\"\",\"url\":\"https://example.com/two\"}]},\"credits_charged\":1}");
        AutomatioSearchProvider provider = provider(" test-key\n", stub);
        provider.setCountry("de");
        provider.setLanguage(" de ");

        List<SearchResult> results = provider.search(request(" agents flex "));

        assertEquals(2, results.size());
        assertEquals("First", results.get(0).getTitle());
        assertEquals("https://example.com/one", results.get(0).getUrl());
        assertEquals("Summary", results.get(0).getDescription());
        assertEquals("Aug 8, 2026", results.get(0).getMetadata("date"));
        assertEquals("https://example.com/two", results.get(1).getTitle());
        assertNull(results.get(1).getDescription());
        assertNull(results.get(1).getMetadata("date"));

        assertEquals("POST", stub.request.method());
        assertEquals("https://automatio.ai/api/v1/tools/web_search", stub.request.url().toString());
        assertEquals("Bearer test-key", stub.request.header("Authorization"));
        assertEquals("agents-flex", stub.request.header("User-Agent"));
        JSONObject sent = stub.sentJson();
        assertEquals("agents flex", sent.getString("query"));
        assertEquals("de", sent.getString("country"));
        assertEquals("de", sent.getString("language"));
    }

    @Test
    public void shouldSendOnlyTheQueryByDefault() {
        StubInterceptor stub = new StubInterceptor(200, EMPTY);
        SearchRequest request = request("q");
        request.setAllowedDomains(Collections.singletonList(" "));
        assertTrue(provider("test-key", stub).search(request).isEmpty());
        assertEquals(Collections.singleton("query"), stub.sentJson().keySet());
        assertEquals("q", stub.sentJson().getString("query"));
    }

    @Test
    public void shouldCutTheResultsToMaxResults() {
        StubInterceptor stub = new StubInterceptor(200, rows("https://a.example", "https://b.example", "https://c.example"));
        int[][] cases = {{1, 1}, {2, 2}, {10, 3}};
        for (int[] pair : cases) {
            SearchRequest request = request("q");
            request.setMaxResults(pair[0]);
            assertEquals(pair[1], provider("test-key", stub).search(request).size());
        }

        StubInterceptor unused = new StubInterceptor(200, EMPTY);
        SearchRequest none = request("q");
        none.setMaxResults(0);
        assertTrue(provider("test-key", unused).search(none).isEmpty());
        assertNull(unused.request);
    }

    @Test
    public void shouldFilterDomainsInTheQueryAndInTheResults() {
        String body = rows("https://docs.example.com/a", "https://notexample.com/b", "https://old.example.com/c", "https://other.org/d");
        StubInterceptor stub = new StubInterceptor(200, body);
        SearchRequest request = request("q");
        request.setAllowedDomains(Arrays.asList(" https://Example.com/path ", null));
        request.setBlockedDomains(Collections.singletonList("*.old.example.com"));

        List<SearchResult> results = provider("test-key", stub).search(request);

        assertEquals("q site:example.com -site:old.example.com", stub.sentJson().getString("query"));
        assertEquals(1, results.size());
        assertEquals("https://docs.example.com/a", results.get(0).getUrl());

        request.setAllowedDomains(Arrays.asList("example.com", "other.org"));
        assertEquals(2, provider("test-key", stub).search(request).size());
        assertEquals("q (site:example.com OR site:other.org) -site:old.example.com", stub.sentJson().getString("query"));

        request.setAllowedDomains(Collections.singletonList("not a domain"));
        assertThrows(IllegalArgumentException.class, () -> provider("test-key", stub).search(request));
    }

    @Test
    public void shouldFailOnHttpErrorsWithoutEchoingTheBody() {
        String[][] cases = {
            {"401", " (check the Automatio API key)"},
            {"402", " (the Automatio account has no credits left, or the key has used its budget)"},
            {"403", " (the Automatio API key may not use web search)"},
            {"429", " (rate limited, try again later)"},
            {"500", ""}
        };
        for (String[] pair : cases) {
            StubInterceptor stub = new StubInterceptor(Integer.parseInt(pair[0]), "{\"error\":\"test-key\"}");
            SearchException exception = assertThrows(SearchException.class,
                () -> provider("test-key", stub).search(request("q")));
            assertEquals("Automatio Search HTTP Error: " + pair[0] + pair[1], exception.getMessage());
            assertNull(exception.getCause());
        }
    }

    @Test
    public void shouldNameTheTransportErrorTypeOnly() {
        Interceptor failing = chain -> {
            throw new SocketTimeoutException("timeout talking to automatio.ai");
        };
        SearchException exception = assertThrows(SearchException.class,
            () -> provider("test-key", failing).search(request("q")));
        assertEquals("Automatio search failed (SocketTimeoutException)", exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    public void shouldRejectBodiesWithoutAResultList() {
        for (String body : new String[]{"", "{}", "[]", "not json", "{\"data\":null}", "{\"data\":{\"results\":null}}"}) {
            SearchException exception = assertThrows(SearchException.class,
                () -> provider("test-key", new StubInterceptor(200, body)).search(request("q")));
            assertEquals("Invalid Automatio search response", exception.getMessage());
            assertNull(exception.getCause());
        }
    }

    @Test
    public void shouldRejectInvalidArgumentsWithoutEchoingTheKey() {
        for (String key : new String[]{"SECRET\nKEY", "SECRÉTKEY", "SECRET KEY"}) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new AutomatioSearchProvider(key));
            assertFalse(exception.getMessage().contains("SEC"));
        }
        assertThrows(IllegalArgumentException.class, () -> new AutomatioSearchProvider(null));
        assertThrows(IllegalArgumentException.class, () -> new AutomatioSearchProvider(" "));
        assertThrows(IllegalArgumentException.class, () -> new AutomatioSearchProvider("test-key", null));

        StubInterceptor stub = new StubInterceptor(200, EMPTY);
        assertThrows(IllegalArgumentException.class, () -> provider("test-key", stub).search(null));
        assertThrows(IllegalArgumentException.class, () -> provider("test-key", stub).search(request(" ")));
        assertNull(stub.request);
    }

    @Test
    public void shouldSetACallTimeoutOnlyWhenTheClientHasNone() {
        StubInterceptor stub = new StubInterceptor(200, EMPTY);
        provider("test-key", stub).search(request("q"));
        assertEquals(TimeUnit.SECONDS.toNanos(60), stub.callTimeoutNanos);

        OkHttpClient custom = new OkHttpClient.Builder().addInterceptor(stub).callTimeout(5, TimeUnit.SECONDS).build();
        new AutomatioSearchProvider("test-key", custom).search(request("q"));
        assertEquals(TimeUnit.SECONDS.toNanos(5), stub.callTimeoutNanos);
    }

    @Test
    public void shouldWorkThroughWebSearchTool() {
        StubInterceptor stub = new StubInterceptor(200, "{\"data\":{\"results\":["
            + "{\"url\":\"https://docs.example.com/a\",\"title\":\"Kept\",\"description\":\"Summary\"}]}}");
        WebSearchTool tool = WebSearchTool.builder().provider(provider("test-key", stub)).maxResults(3).build();

        String markdown = tool.webSearch("agents flex", Collections.singletonList("example.com"), null);

        assertEquals("# Kept\n\nURL: https://docs.example.com/a\n\nSummary", markdown);
    }

    private static String rows(String... urls) {
        StringBuilder rows = new StringBuilder();
        for (String url : urls) {
            rows.append(rows.length() == 0 ? "" : ",").append("{\"title\":\"T\",\"url\":\"").append(url).append("\"}");
        }
        return "{\"data\":{\"results\":[" + rows + "]}}";
    }

    private static SearchRequest request(String query) {
        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        return request;
    }

    private static AutomatioSearchProvider provider(String apiKey, Interceptor interceptor) {
        return new AutomatioSearchProvider(apiKey, new OkHttpClient.Builder().addInterceptor(interceptor).build());
    }

    private static class StubInterceptor implements Interceptor {
        private final int responseCode;
        private final String responseBody;
        private Request request;
        private long callTimeoutNanos;

        private StubInterceptor(int responseCode, String responseBody) {
            this.responseCode = responseCode;
            this.responseBody = responseBody;
        }

        private JSONObject sentJson() {
            try {
                Buffer buffer = new Buffer();
                request.body().writeTo(buffer);
                return JSON.parseObject(buffer.readUtf8());
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public Response intercept(Chain chain) {
            request = chain.request();
            callTimeoutNanos = chain.call().timeout().timeoutNanos();
            return new Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(responseCode)
                .message("stub")
                .body(ResponseBody.create(responseBody, MediaType.parse("application/json")))
                .build();
        }
    }
}
