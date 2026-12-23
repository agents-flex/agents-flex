package com.agentsflex.websearch.searchapi;

import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.agentsflex.websearch.WebSearchTool;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class SearchApiSearchProviderTest {

    private static final String GOTO = "https://www.google.com/goto?url=";

    @Test
    public void shouldMapRequestAndParseResults() {
        StubInterceptor stub = new StubInterceptor(organic(
            "{\"link\":\"javascript:alert(1)\",\"title\":\"Script\"}",
            "{\"title\":\"No link\"}",
            "\"not a row\"",
            "{\"link\":\"https://user:pass@example.com/\",\"title\":\"Userinfo\"}",
            row("https://example.com/one", "First", null, null),
            "{\"link\":\"https://example.com/two\",\"title\":\"\",\"snippet\":5}",
            row("https://example.com/three", "Third", null, null)));
        SearchRequest request = request("agents flex");
        request.setMaxResults(2);

        List<SearchResult> results = provider(" sk-test\n", stub).search(request);

        assertEquals(Arrays.asList("https://example.com/one", "https://example.com/two"), urls(results));
        assertEquals("First", results.get(0).getTitle());
        assertEquals("Snippet", results.get(0).getDescription());
        assertEquals("https://example.com/two", results.get(1).getTitle());
        assertNull(results.get(1).getDescription());
        // No redirect link, so no resolve request.
        assertEquals(1, stub.requests.size());
        Request sent = stub.requests.get(0);
        assertEquals("GET", sent.method());
        assertEquals("https://www.searchapi.io/api/v1/search?engine=google&q=agents%20flex", sent.url().toString());
        assertEquals("Bearer sk-test", sent.header("Authorization"));
        assertEquals("agents-flex", sent.header("User-Agent"));
    }

    @Test
    public void shouldResolveAllRedirectsInOneRequest() {
        StubInterceptor stub = new StubInterceptor(
            organic(row(GOTO + "A", "One", "tok-a", "one.example"),
                row("https://direct.example/", "Two", null, null),
                row(GOTO + "B", "Three", "tok-b", null),
                row(GOTO + "C", "Four", "tok-c", "four.example"),
                row(GOTO + "D", "Five", "tok-d", "five.example")),
            "{\"results\":[{\"id\":\"2\",\"link\":\"https://three.example/page\"},"
                + "{\"id\":\"0\",\"link\":\"https://one.example/page\"},"
                + "{\"id\":\"3\",\"link\":\"javascript:alert(1)\"},"
                + "{\"id\":\"4\",\"link_token\":\"tok-d\",\"link\":\"https://www.google.com/url?q=x\"},"
                + "{\"id\":\"1\",\"link\":\"https://not-asked.example/\"},\"noise\"]}");

        List<SearchResult> results = resolving(stub).search(request("q"));

        assertEquals(Arrays.asList("https://one.example/page", "https://direct.example/", "https://three.example/page",
            GOTO + "C", GOTO + "D"), urls(results));
        assertEquals(Arrays.asList("One", "Two", "Three", "Four (four.example)", "Five (five.example)"), titles(results));
        assertEquals(2, stub.requests.size());
        assertEquals("POST", stub.requests.get(1).method());
        assertEquals("google_resolve", stub.requests.get(1).url().queryParameter("engine"));
        assertEquals("Bearer sk-test", stub.requests.get(1).header("Authorization"));
        JSONArray sent = JSON.parseObject(stub.bodies.get(1)).getJSONArray("results");
        assertEquals(4, sent.size());
        assertEquals("tok-a", sent.getJSONObject(0).getString("link_token"));
        assertEquals("2", sent.getJSONObject(1).getString("id"));
    }

    @Test
    public void shouldKeepRedirectsWhenResolveFails() {
        String page = organic(row(GOTO + "A", "One", "tok-a", "one.example"), row(GOTO + "B", "Two", "tok-b", null));
        for (String answer : new String[]{"500", "not json", "[]", "{}", "{\"results\":{}}"}) {
            StubInterceptor stub = new StubInterceptor(page, answer);
            List<SearchResult> results = resolving(stub).search(request("q"));
            assertEquals(answer, Arrays.asList(GOTO + "A", GOTO + "B"), urls(results));
            assertEquals(answer, Arrays.asList("One (one.example)", "Two"), titles(results));
            assertEquals(2, stub.requests.size());
        }
    }

    @Test
    public void shouldKeepRedirectsAndNameTheSiteByDefault() {
        StubInterceptor stub = new StubInterceptor(organic(row(GOTO + "A", "One", "tok-a", "one.example")));

        List<SearchResult> results = provider("sk-test", stub).search(request("q"));

        assertEquals(Collections.singletonList(GOTO + "A"), urls(results));
        assertEquals(Collections.singletonList("One (one.example)"), titles(results));
        assertEquals(1, stub.requests.size());
    }

    @Test
    public void shouldResolveOnlyTheResultsItReturns() {
        StubInterceptor stub = new StubInterceptor(
            organic(row(GOTO + "A", "One", "tok-a", "one.example"), row(GOTO + "B", "Two", "tok-b", "two.example")),
            "{\"results\":[{\"id\":\"0\",\"link\":\"https://one.example/\"}]}");
        SearchRequest request = request("q");
        request.setMaxResults(1);

        assertEquals(Collections.singletonList("https://one.example/"), urls(resolving(stub).search(request)));
        assertEquals(1, JSON.parseObject(stub.bodies.get(1)).getJSONArray("results").size());
    }

    @Test
    public void shouldSendSiteOperatorsAndFilterByTheRealHost() {
        String page = organic(
            row("https://docs.example.com/a", "Allowed", null, null),
            row("https://leak.test/", "Leaked by Google", null, null),
            row(GOTO + "A", "Blocked site", "tok-a", "spam.example.com"),
            row(GOTO + "B", "Unknown, allowed", "tok-b", null),
            row(GOTO + "C", "Unknown, elsewhere", "tok-c", null),
            row(GOTO + "D", "Unknown, unresolved", "tok-d", null));
        StubInterceptor stub = new StubInterceptor(page,
            "{\"results\":[{\"id\":\"1\",\"link\":\"https://example.com/b\"},{\"id\":\"2\",\"link\":\"https://leak.test/c\"},"
                + "{\"id\":\"3\",\"link_token\":\"tok-d\"}]}");
        SearchRequest request = request("q");
        request.setAllowedDomains(Arrays.asList("Example.com", " ", "https://tokio.rs/guide"));
        request.setBlockedDomains(Collections.singletonList("*.spam.example.com."));

        List<SearchResult> results = resolving(stub).search(request);

        assertEquals(Arrays.asList("https://docs.example.com/a", "https://example.com/b"), urls(results));
        assertEquals("q (site:example.com OR site:tokio.rs) -site:spam.example.com",
            stub.requests.get(0).url().queryParameter("q"));
        assertThrows(IllegalArgumentException.class, () -> {
            request.setAllowedDomains(Collections.singletonList("a.com OR site:b.com"));
            resolving(stub).search(request);
        });
    }

    @Test
    public void shouldPassResolvedLinksThroughWebSearchToolFilter() {
        StubInterceptor stub = new StubInterceptor(organic(row(GOTO + "A", "One", "tok-a", "docs.example.com")),
            "{\"results\":[{\"id\":\"0\",\"link\":\"https://docs.example.com/page\"}]}");
        String markdown = new WebSearchTool(resolving(stub))
            .webSearch("q", Collections.singletonList("example.com"), null);
        assertTrue(markdown, markdown.contains("https://docs.example.com/page"));
        assertEquals("q site:example.com", stub.requests.get(0).url().queryParameter("q"));
    }

    @Test
    public void shouldReturnNothingForAnEmptySearch() {
        for (String body : new String[]{
            "{\"search_metadata\":{},\"error\":\"Google didn't return any results.\"}",
            "{\"organic_results\":[]}"}) {
            assertTrue(provider("sk-test", new StubInterceptor(body)).search(request("q")).isEmpty());
        }
    }

    @Test
    public void shouldRejectInvalidBodiesWithoutEchoingThem() {
        for (String body : new String[]{"{}", "{\"organic_results\":{}}", organic("null", "{\"title\":\"No link\"}"), "not json", "[]", "",
            "{\"search_metadata\":{},\"search_information\":{}}", "{\"organic_results\":[],\"error\":\"for sk-test\"}",
            "{\"search_metadata\":{},\"error\":\"failed for sk-test\"}"}) {
            SearchException exception = assertThrows(SearchException.class,
                () -> provider("sk-test", new StubInterceptor(body)).search(request("q")));
            assertTrue(exception.getMessage(), exception.getMessage().startsWith("Invalid SearchApi search response")
                || exception.getMessage().equals("SearchApi returned no result list, try again")
                || exception.getMessage().startsWith("SearchApi search failed ("));
            assertFalse(exception.getMessage().contains("sk-test"));
            assertNull(exception.getCause());
        }
    }

    @Test
    public void shouldFailOnHttpAndTransportErrorsWithoutDetails() {
        assertEquals("SearchApi HTTP Error: 401 (check the SearchApi API key)", failure(new StubInterceptor("401")));
        assertEquals("SearchApi HTTP Error: 429 (rate limited, try again later)", failure(new StubInterceptor("429")));
        assertEquals("SearchApi HTTP Error: 302", failure(new StubInterceptor("302")));
        assertEquals("SearchApi search failed (SocketTimeoutException)", failure(chain -> {
            throw new java.net.SocketTimeoutException("timeout talking to www.searchapi.io");
        }));
    }

    @Test
    public void shouldRejectBlankQueriesAndMalformedKeysWithoutEchoingThem() {
        for (String key : new String[]{"sk-SEC\nRETKEY", "sk-SEC\rRETKEY", "sk-SECRÉTKEY", "sk SECRETKEY"}) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new SearchApiSearchProvider(key, new OkHttpClient()));
            assertFalse(exception.getMessage().contains("SEC"));
        }
        assertThrows(IllegalArgumentException.class, () -> new SearchApiSearchProvider(" "));
        StubInterceptor stub = new StubInterceptor("{}");
        assertThrows(IllegalArgumentException.class, () -> provider("sk-test", stub).search(request(" ")));
        assertTrue(stub.requests.isEmpty());
    }

    private static String failure(Interceptor interceptor) {
        SearchException exception = assertThrows(SearchException.class,
            () -> provider("sk-test", interceptor).search(request("q")));
        assertNull(exception.getCause());
        return exception.getMessage();
    }

    private static String organic(String... rows) {
        return "{\"search_metadata\":{},\"organic_results\":[" + String.join(",", rows) + "]}";
    }

    private static String row(String link, String title, String token, String domain) {
        return "{\"link\":\"" + link + "\",\"title\":\"" + title + "\",\"snippet\":\"Snippet\""
            + (token == null ? "" : ",\"link_token\":\"" + token + "\"")
            + (domain == null ? "" : ",\"domain\":\"" + domain + "\"") + "}";
    }

    private static List<String> urls(List<SearchResult> results) {
        List<String> urls = new ArrayList<>();
        for (SearchResult result : results) urls.add(result.getUrl());
        return urls;
    }

    private static List<String> titles(List<SearchResult> results) {
        List<String> titles = new ArrayList<>();
        for (SearchResult result : results) titles.add(result.getTitle());
        return titles;
    }

    private static SearchRequest request(String query) {
        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        return request;
    }

    private static SearchApiSearchProvider provider(String key, Interceptor interceptor) {
        return new SearchApiSearchProvider(key, new OkHttpClient.Builder().addInterceptor(interceptor).build());
    }

    private static SearchApiSearchProvider resolving(Interceptor interceptor) {
        SearchApiSearchProvider provider = provider("sk-test", interceptor);
        provider.setResolveLinks(true);
        return provider;
    }

    /** Answers the requests in order. An answer that is a number is sent as that HTTP status. */
    private static class StubInterceptor implements Interceptor {
        private final String[] answers;
        private final List<Request> requests = new ArrayList<>();
        private final List<String> bodies = new ArrayList<>();

        private StubInterceptor(String... answers) {
            this.answers = answers;
        }

        @Override
        public Response intercept(Chain chain) throws IOException {
            Request request = chain.request();
            Buffer sent = new Buffer();
            if (request.body() != null) request.body().writeTo(sent);
            bodies.add(sent.readUtf8());
            String answer = answers[requests.size()];
            requests.add(request);
            boolean status = answer.matches("\\d{3}");
            return new Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(status ? Integer.parseInt(answer) : 200)
                .message("stub")
                .body(ResponseBody.create(status ? "{\"error\":\"rejected sk-test\"}" : answer,
                    MediaType.parse("application/json")))
                .build();
        }
    }
}
