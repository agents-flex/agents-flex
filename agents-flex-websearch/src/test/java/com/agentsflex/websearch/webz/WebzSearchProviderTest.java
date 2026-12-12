package com.agentsflex.websearch.webz;

import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.Test;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class WebzSearchProviderTest {
    private Request sent;
    private JSONObject payload;

    private WebzSearchProvider provider(int code, String body) {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            sent = chain.request();
            Buffer buffer = new Buffer();
            sent.body().writeTo(buffer);
            payload = JSON.parseObject(buffer.readUtf8());
            return new Response.Builder().request(sent).protocol(Protocol.HTTP_1_1)
                .code(code).message("stub")
                .body(ResponseBody.create(body, MediaType.parse("application/json"))).build();
        }).build();
        return new WebzSearchProvider("test-token", client);
    }

    private SearchRequest request() {
        SearchRequest request = new SearchRequest();
        request.setQuery("recent battery research");
        return request;
    }

    @Test
    public void mapsFiltersAndUsesTheMatchedPassageBeforeTheSummary() {
        WebzSearchProvider provider = provider(200, "{\"results\":[null,{},"
            + "{\"article\":{\"title\":42,\"url\":\"https://example.org/invalid\"}},"
            + "{\"article\":{\"title\":\"Missing URL\"}},"
            + "{\"article\":{\"title\":\"A\",\"url\":\"https://example.org/a\",\"summary\":\"Summary\","
            + "\"published_at\":\"2026-12-01\"},\"chunk\":{\"text\":\"Excerpt\"},"
            + "\"metadata\":{\"country\":\"GB\"},\"score\":8},"
            + "{\"article\":{\"title\":\"B\",\"url\":\"https://example.org/b\",\"summary\":\"Fallback\"}},"
            + "{\"article\":{\"title\":\"C\",\"url\":\"https://example.org/c\"}}]}");
        SearchRequest request = request();
        request.setMaxResults(2);
        request.setAllowedDomains(Collections.singletonList("example.org"));
        request.setBlockedDomains(Collections.singletonList("example.net"));
        List<SearchResult> results = provider.search(request, Collections.singletonMap("country",
            Collections.singletonList("GB")));

        assertEquals("POST", sent.method());
        assertEquals("https://api.webz.io/api/news/context", sent.url().toString());
        assertEquals("Bearer test-token", sent.header("Authorization"));
        assertFalse(payload.toJSONString().contains("test-token"));
        assertEquals(request.getQuery(), payload.getString("query"));
        assertEquals(2, payload.getIntValue("k"));
        JSONObject filters = payload.getJSONObject("filters");
        assertEquals(request.getAllowedDomains(), filters.getJSONArray("domain"));
        assertEquals(request.getBlockedDomains(), filters.getJSONArray("exclude_domain"));
        assertEquals(Collections.singletonList("GB"), filters.getJSONArray("country"));
        assertEquals(2, results.size());
        SearchResult first = results.get(0);
        assertEquals("A", first.getTitle());
        assertEquals("https://example.org/a", first.getUrl());
        assertEquals("Excerpt", first.getDescription());
        assertEquals("GB", first.getMetadata("country"));
        assertEquals(8, first.getMetadata("score"));
        assertEquals("2026-12-01", first.getMetadata("published_at"));
        assertEquals("Fallback", results.get(1).getDescription());
    }

    @Test
    public void omitsEmptyFiltersAndDefaultsToTen() {
        SearchRequest request = request();
        request.setMaxResults(null);
        request.setAllowedDomains(Collections.emptyList());
        assertTrue(provider(200, "{\"results\":[]}").search(request).isEmpty());
        assertEquals(10, payload.getIntValue("k"));
        assertFalse(payload.containsKey("filters"));
    }

    @Test
    public void rejectsInvalidInputBeforeAnyCall() {
        WebzSearchProvider provider = provider(200, "{}");
        assertThrows(IllegalArgumentException.class, () -> new WebzSearchProvider(" "));
        assertThrows(IllegalArgumentException.class, () -> provider.search(null));
        SearchRequest request = request();
        request.setMaxResults(101);
        assertThrows(IllegalArgumentException.class, () -> provider.search(request));
        request.setMaxResults(1);
        request.setQuery(String.join(" ", Collections.nCopies(101, "word")));
        assertThrows(IllegalArgumentException.class, () -> provider.search(request));
        request.setQuery(String.join("", Collections.nCopies(751, "a")));
        assertThrows(IllegalArgumentException.class, () -> provider.search(request));
        assertNull(sent);
    }

    @Test
    public void distinguishesErrorsFromEmptyResultsWithoutEchoingTheResponse() {
        SearchException failure = assertThrows(SearchException.class,
            () -> provider(429, "{\"detail\":\"test-token\"}").search(request()));
        assertEquals("Webz.io News Search HTTP Error: 429", failure.getMessage());
        assertThrows(SearchException.class, () -> provider(200, "{}").search(request()));
        assertThrows(SearchException.class, () -> provider(200, "invalid").search(request()));
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            throw new IOException("test-token");
        }).build();
        SearchException io = assertThrows(SearchException.class,
            () -> new WebzSearchProvider("test-token", client).search(request()));
        assertFalse(io.getMessage().contains("test-token"));
        assertNull(io.getCause());
    }
}
