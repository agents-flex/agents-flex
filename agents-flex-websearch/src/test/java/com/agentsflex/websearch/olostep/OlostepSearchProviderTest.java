package com.agentsflex.websearch.olostep;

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

public class OlostepSearchProviderTest {

    private static final String EMPTY = "{\"result\":{\"links\":[]}}";

    @Test
    public void shouldMapRequestAndParseResults() {
        StubInterceptor stub = new StubInterceptor(200, "{\"id\":\"search_1\",\"object\":\"search\",\"credits_consumed\":15,"
            + "\"result\":{\"json_content\":null,\"links\":["
            + "{\"url\":\"https://example.com/one\",\"title\":\"First\",\"description\":\"Summary\",\"published_at\":\"2026-12-01\"},"
            + "{\"title\":\"No url\",\"description\":\"Skipped\"},"
            + "\"not a row\","
            + "{\"url\":\"https://example.com/two\",\"title\":null,\"description\":null,\"published_at\":null}]}}");
        SearchRequest request = request("agents flex");
        request.setMaxResults(5);
        request.setAllowedDomains(Arrays.asList(" example.com ", " ", null));
        request.setBlockedDomains(Collections.singletonList("spam.example"));

        List<SearchResult> results = provider(" test-key\n", stub).search(request);

        assertEquals(2, results.size());
        assertEquals("First", results.get(0).getTitle());
        assertEquals("https://example.com/one", results.get(0).getUrl());
        assertEquals("Summary", results.get(0).getDescription());
        assertEquals("2026-12-01", results.get(0).getMetadata("published_at"));
        assertEquals("https://example.com/two", results.get(1).getTitle());
        assertNull(results.get(1).getDescription());
        assertNull(results.get(1).getMetadata("published_at"));

        assertEquals("POST", stub.request.method());
        assertEquals("https://api.olostep.com/v1/searches", stub.request.url().toString());
        assertEquals("Bearer test-key", stub.request.header("Authorization"));
        assertEquals("agents-flex", stub.request.header("User-Agent"));
        JSONObject sent = stub.sentJson();
        assertEquals("agents flex", sent.getString("query"));
        assertEquals(5, sent.getIntValue("limit"));
        assertEquals(Collections.singletonList("example.com"), sent.getList("include_domains", String.class));
        assertEquals(Collections.singletonList("spam.example"), sent.getList("exclude_domains", String.class));
    }

    @Test
    public void shouldKeepTheLimitInTheAcceptedRangeAndOmitUnsetFields() {
        int[][] cases = {{0, 1}, {1, 1}, {25, 25}, {100, 25}};
        for (int[] pair : cases) {
            StubInterceptor stub = new StubInterceptor(200, EMPTY);
            SearchRequest request = request("q");
            request.setMaxResults(pair[0]);
            assertTrue(provider("test-key", stub).search(request).isEmpty());
            assertEquals(pair[1], stub.sentJson().getIntValue("limit"));
        }

        StubInterceptor stub = new StubInterceptor(200, EMPTY);
        SearchRequest request = request("q");
        request.setMaxResults(null);
        request.setAllowedDomains(Collections.singletonList(" "));
        provider("test-key", stub).search(request);
        assertEquals(Collections.singleton("query"), stub.sentJson().keySet());
    }

    @Test
    public void shouldShortenLongDescriptions() {
        char[] filler = new char[1999];
        Arrays.fill(filler, 'a');
        String text = new String(filler);
        // Exactly 2000 characters, 2001 characters, and an emoji across the cut.
        String[][] cases = {{text + "b", text + "b"}, {text + "bc", text + "b..."}, {text + "\uD83D\uDE00", text + "..."}};
        for (String[] pair : cases) {
            JSONObject link = new JSONObject();
            link.put("url", "https://example.com");
            link.put("description", pair[0]);
            StubInterceptor stub = new StubInterceptor(200, "{\"result\":{\"links\":[" + link.toJSONString() + "]}}");
            assertEquals(pair[1], provider("test-key", stub).search(request("q")).get(0).getDescription());
        }
    }

    @Test
    public void shouldFailOnHttpErrorsWithoutEchoingTheBody() {
        String[][] cases = {
            {"401", " (check the Olostep API key)"},
            {"402", " (the Olostep account has no credits left)"},
            {"429", " (rate limited, try again later)"},
            {"500", ""}
        };
        for (String[] pair : cases) {
            StubInterceptor stub = new StubInterceptor(Integer.parseInt(pair[0]), "{\"detail\":\"test-key\"}");
            SearchException exception = assertThrows(SearchException.class,
                () -> provider("test-key", stub).search(request("q")));
            assertEquals("Olostep Search HTTP Error: " + pair[0] + pair[1], exception.getMessage());
            assertNull(exception.getCause());
        }
    }

    @Test
    public void shouldNameTheTransportErrorTypeOnly() {
        Interceptor failing = chain -> {
            throw new SocketTimeoutException("timeout talking to api.olostep.com");
        };
        SearchException exception = assertThrows(SearchException.class,
            () -> provider("test-key", failing).search(request("q")));
        assertEquals("Olostep search failed (SocketTimeoutException)", exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    public void shouldRejectBodiesWithoutALinksList() {
        for (String body : new String[]{"", "{}", "[]", "not json", "{\"result\":null}", "{\"result\":{\"links\":null}}"}) {
            SearchException exception = assertThrows(SearchException.class,
                () -> provider("test-key", new StubInterceptor(200, body)).search(request("q")));
            assertEquals("Invalid Olostep search response", exception.getMessage());
            assertNull(exception.getCause());
        }
    }

    @Test
    public void shouldRejectInvalidArgumentsWithoutEchoingTheKey() {
        for (String key : new String[]{"SECRET\nKEY", "SECRÉTKEY", "SECRET KEY"}) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new OlostepSearchProvider(key));
            assertFalse(exception.getMessage().contains("SEC"));
        }
        assertThrows(IllegalArgumentException.class, () -> new OlostepSearchProvider(null));
        assertThrows(IllegalArgumentException.class, () -> new OlostepSearchProvider(" "));
        assertThrows(IllegalArgumentException.class, () -> new OlostepSearchProvider("test-key", null));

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
        new OlostepSearchProvider("test-key", custom).search(request("q"));
        assertEquals(TimeUnit.SECONDS.toNanos(5), stub.callTimeoutNanos);
    }

    @Test
    public void shouldWorkThroughWebSearchTool() {
        StubInterceptor stub = new StubInterceptor(200, "{\"result\":{\"links\":["
            + "{\"url\":\"https://docs.example.com/a\",\"title\":\"Kept\",\"description\":\"Summary\"}]}}");
        WebSearchTool tool = WebSearchTool.builder().provider(provider("test-key", stub)).maxResults(3).build();

        String markdown = tool.webSearch("agents flex", Collections.singletonList("example.com"), null);

        assertEquals("# Kept\n\nURL: https://docs.example.com/a\n\nSummary", markdown);
        assertEquals(3, stub.sentJson().getIntValue("limit"));
    }

    private static SearchRequest request(String query) {
        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        return request;
    }

    private static OlostepSearchProvider provider(String apiKey, Interceptor interceptor) {
        return new OlostepSearchProvider(apiKey, new OkHttpClient.Builder().addInterceptor(interceptor).build());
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
