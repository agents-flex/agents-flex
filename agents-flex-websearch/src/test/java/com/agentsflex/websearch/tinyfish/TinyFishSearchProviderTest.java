package com.agentsflex.websearch.tinyfish;

import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class TinyFishSearchProviderTest {

    @Test
    public void shouldMapRequestAndParseResults() {
        StubInterceptor interceptor = new StubInterceptor(200,
            "{\"query\":\"agents flex\",\"results\":["
                + "{\"position\":1,\"url\":\"javascript:alert(1)\",\"title\":\"Script\"},"
                + "{\"position\":2,\"title\":\"No url\"},"
                + "\"not a row\","
                + "{\"position\":3,\"url\":\"https://example.com/one\",\"title\":\"First\",\"snippet\":\"Summary\",\"date\":\"2026-12-01\"},"
                + "{\"position\":4,\"url\":\"https://example.com/two\",\"title\":\"\",\"snippet\":5},"
                + "{\"position\":5,\"url\":\"https://example.com/three\",\"title\":\"Third\",\"snippet\":\"Cut\"}],"
                + "\"total_results\":6,\"page\":0}");
        TinyFishSearchProvider provider = new TinyFishSearchProvider(" tf-test\n", client(interceptor));
        SearchRequest request = new SearchRequest();
        request.setQuery("agents flex");
        request.setMaxResults(2);
        request.setAllowedDomains(Arrays.asList("example.com", " ", "https://docs.example.com/guide"));
        request.setBlockedDomains(Collections.singletonList("spam.example"));

        List<SearchResult> results = provider.search(request);

        assertEquals(2, results.size());
        assertEquals("First", results.get(0).getTitle());
        assertEquals("https://example.com/one", results.get(0).getUrl());
        assertEquals("Summary", results.get(0).getDescription());
        assertEquals("https://example.com/two", results.get(1).getTitle());
        assertNull(results.get(1).getDescription());
        assertEquals("GET", interceptor.request.method());
        assertEquals("https://api.search.tinyfish.ai/", interceptor.request.url().newBuilder().query(null).build().toString());
        assertEquals("agents flex", interceptor.request.url().queryParameter("query"));
        assertEquals("example.com,docs.example.com", interceptor.request.url().queryParameter("include_domains"));
        assertEquals("spam.example", interceptor.request.url().queryParameter("exclude_domains"));
        assertEquals("tf-test", interceptor.request.header("X-API-Key"));
        assertEquals("agents-flex", interceptor.request.header("X-TF-Client-Name"));
        assertEquals("agents-flex", interceptor.request.header("User-Agent"));
    }

    @Test
    public void shouldFailOnHttpErrorWithoutEchoingTheBody() {
        StubInterceptor interceptor = new StubInterceptor(401, "{\"detail\":\"invalid key tf-test\"}");
        TinyFishSearchProvider provider = new TinyFishSearchProvider("tf-test", client(interceptor));

        SearchException exception = assertThrows(SearchException.class, () -> provider.search(request("q")));

        assertEquals("TinyFish Search HTTP Error: 401 (check the TinyFish API key)", exception.getMessage());
        assertNull(exception.getCause());

        TinyFishSearchProvider refused = new TinyFishSearchProvider("tf-test", client(new StubInterceptor(403, "{}")));
        assertEquals("TinyFish Search HTTP Error: 403 (refused by TinyFish's upstream search service)",
            assertThrows(SearchException.class, () -> refused.search(request("q"))).getMessage());
        TinyFishSearchProvider broke = new TinyFishSearchProvider("tf-test", client(new StubInterceptor(402, "{}")));
        assertEquals("TinyFish Search HTTP Error: 402 (the TinyFish account has no credits left)",
            assertThrows(SearchException.class, () -> broke.search(request("q"))).getMessage());
    }

    @Test
    public void shouldNotFollowRedirects() {
        TinyFishSearchProvider provider = new TinyFishSearchProvider("tf-test", new OkHttpClient());
        // The provider builds its own client from the one passed in.
        assertFalse(providerClient(provider).followRedirects());
        assertFalse(providerClient(provider).followSslRedirects());
        assertEquals(30_000, providerClient(provider).callTimeoutMillis());
    }

    @Test
    public void shouldNameTheTransportErrorTypeOnly() {
        Interceptor failing = chain -> {
            throw new java.net.SocketTimeoutException("timeout talking to api.search.tinyfish.ai");
        };
        TinyFishSearchProvider provider = new TinyFishSearchProvider("tf-test", client(failing));
        SearchException exception = assertThrows(SearchException.class, () -> provider.search(request("q")));
        assertEquals("TinyFish search failed (SocketTimeoutException)", exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    public void shouldCountQueryLengthInCodePoints() {
        StubInterceptor interceptor = new StubInterceptor(200, "{\"results\":[]}");
        TinyFishSearchProvider provider = new TinyFishSearchProvider("tf-test", client(interceptor));
        StringBuilder emoji = new StringBuilder();
        for (int i = 0; i < 2000; i++) emoji.append("\uD83D\uDE00");
        provider.search(request(emoji.toString()));
        assertEquals(emoji.toString(), interceptor.request.url().queryParameter("query"));
    }

    @Test
    public void shouldRejectBodiesWithoutAResultsList() {
        for (String body : new String[]{"{}", "{\"results\":null}", "not json", "[]"}) {
            TinyFishSearchProvider provider = new TinyFishSearchProvider("tf-test", client(new StubInterceptor(200, body)));
            SearchException exception = assertThrows(SearchException.class, () -> provider.search(request("q")));
            assertTrue(exception.getMessage().startsWith("Invalid TinyFish search response")
                || exception.getMessage().startsWith("TinyFish search failed"));
        }
    }

    @Test
    public void shouldRejectMalformedKeysWithoutEchoingThem() {
        for (String key : new String[]{"tf-SEC\nRETKEY", "tf-SEC\rRETKEY", "tf-SECRÉTKEY", "tf SECRETKEY"}) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new TinyFishSearchProvider(key, new OkHttpClient()));
            assertFalse(exception.getMessage().contains("SEC"));
        }
        assertThrows(IllegalArgumentException.class, () -> new TinyFishSearchProvider(" "));
    }

    @Test
    public void shouldRejectOversizedQueriesAndDomainFilters() {
        StubInterceptor interceptor = new StubInterceptor(200, "{\"results\":[]}");
        TinyFishSearchProvider provider = new TinyFishSearchProvider("tf-test", client(interceptor));
        char[] longQuery = new char[2001];
        Arrays.fill(longQuery, 'q');
        assertThrows(IllegalArgumentException.class, () -> provider.search(request(new String(longQuery))));

        SearchRequest request = request("q");
        char[] longDomain = new char[1001];
        Arrays.fill(longDomain, 'd');
        request.setAllowedDomains(Collections.singletonList(new String(longDomain)));
        assertThrows(IllegalArgumentException.class, () -> provider.search(request));
        assertNull(interceptor.request);
    }

    private static SearchRequest request(String query) {
        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        return request;
    }

    private static OkHttpClient providerClient(TinyFishSearchProvider provider) {
        try {
            java.lang.reflect.Field field = TinyFishSearchProvider.class.getDeclaredField("httpClient");
            field.setAccessible(true);
            return (OkHttpClient) field.get(provider);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static OkHttpClient client(Interceptor interceptor) {
        return new OkHttpClient.Builder().addInterceptor(interceptor).build();
    }

    private static class StubInterceptor implements Interceptor {
        private final int responseCode;
        private final String responseBody;
        private Request request;

        private StubInterceptor(int responseCode, String responseBody) {
            this.responseCode = responseCode;
            this.responseBody = responseBody;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            request = chain.request();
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
