package com.agentsflex.websearch.serpapi;

import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.agentsflex.websearch.WebSearchTool;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class SerpApiSearchProviderTest {

    private static final String KEY = "fake+serpapi/key&value";
    private static final String EMPTY = "{\"organic_results\":[]}";
    private static final OkHttpClient CLIENT = new OkHttpClient();

    private HttpServer server;
    private HttpUrl endpoint;
    private SerpApiSearchProvider provider;
    private final AtomicReference<HttpUrl> sent = new AtomicReference<>();
    private final AtomicReference<String> method = new AtomicReference<>();

    @Before
    public void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        endpoint = HttpUrl.get("http://127.0.0.1:" + server.getAddress().getPort() + "/search.json");
        provider = new SerpApiSearchProvider(" " + KEY + "\n", endpoint, CLIENT);
    }

    @After
    public void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    public void shouldSendEncodedQueryAndMapOnlyRequestedOrganicResults() {
        respond(200, "{\"organic_results\":["
            + "{\"title\":\"No link\"},"
            + "{\"link\":\"javascript:alert(1)\"},"
            + "{\"title\":\"First\",\"link\":\"https://example.com/one\",\"snippet\":\"Summary\",\"position\":3,\"date\":\"Dec 1, 2026\"},"
            + "{\"link\":\"https://example.com/two\"},"
            + "{\"title\":\"Third\",\"link\":\"https://example.com/three\"}]}");
        SearchRequest request = request("Java & café + agents");
        request.setMaxResults(2);

        List<SearchResult> results = provider.search(request);

        assertEquals(2, results.size());
        assertEquals("First", results.get(0).getTitle());
        assertEquals("https://example.com/one", results.get(0).getUrl());
        assertEquals("Summary", results.get(0).getDescription());
        assertEquals(3, results.get(0).getMetadata("position"));
        assertEquals("Dec 1, 2026", results.get(0).getMetadata("date"));
        assertEquals("https://example.com/two", results.get(1).getTitle());
        assertNull(results.get(1).getDescription());
        assertEquals("GET", method.get());
        assertEquals(new HashSet<>(Arrays.asList("engine", "q", "api_key")), sent.get().queryParameterNames());
        assertEquals("google_light", sent.get().queryParameter("engine"));
        assertEquals(request.getQuery(), sent.get().queryParameter("q"));
        assertEquals(KEY, sent.get().queryParameter("api_key"));
    }

    @Test
    public void shouldFilterBeforeLimitingAndRenderThroughWebSearchTool() {
        respond(200, "{\"organic_results\":["
            + "{\"link\":\"https://spam.example.com./a\",\"title\":\"Blocked\"},"
            + "{\"link\":\"https://notexample.com/a\",\"title\":\"Unrelated\"},"
            + "{\"link\":\"https://user@docs.example.com/a\",\"title\":\"Userinfo\"},"
            + "{\"link\":\"https://docs.example.com\\\\a\",\"title\":\"Kept\",\"snippet\":\"Summary\"}]}");
        provider.setGl("ca");
        provider.setHl("fr");
        WebSearchTool tool = WebSearchTool.builder().provider(provider).maxResults(1).build();

        String markdown = tool.webSearch("agents flex", Arrays.asList("example.com", "example.org"),
            Collections.singletonList("spam.example.com"));

        assertEquals("# Kept\n\nURL: https://docs.example.com/a\n\nSummary", markdown);
        assertEquals("agents flex (site:example.com OR site:example.org) -site:spam.example.com", sent.get().queryParameter("q"));
        assertEquals("ca", sent.get().queryParameter("gl"));
        assertEquals("fr", sent.get().queryParameter("hl"));
    }

    @Test
    public void shouldReturnEmptyWhenGoogleLightReportsNoResults() {
        respond(200, "{\"error\":\"Google Light hasn't returned any results for this query.\"}");
        assertTrue(provider.search(request("no matches")).isEmpty());
    }

    @Test
    public void shouldReturnEmptyWhenGoogleReportsNoResults() {
        respond(200, "{\"error\":\"Google hasn't returned any results for this query.\"}");
        assertTrue(provider.search(request("no matches")).isEmpty());
    }

    @Test
    public void shouldReturnEmptyForAnEmptyOrganicList() {
        respond(200, EMPTY);
        assertTrue(provider.search(request("q")).isEmpty());
    }

    @Test
    public void shouldReportUnauthorizedWithoutEchoingTheBody() {
        respond(401, "{\"error\":\"Rejected " + KEY + "\"}");
        assertSafeFailure("SerpApi HTTP Error: 401 (check the SerpApi API key)");
    }

    @Test
    public void shouldReportAccountRestrictions() {
        respond(403, "{\"error\":\"Account not allowed\"}");
        assertSafeFailure("SerpApi HTTP Error: 403 (check SerpApi account access)");
    }

    @Test
    public void shouldReportLimitsWithoutEchoingTheBody() {
        respond(429, "{\"error\":\"Quota exceeded for " + KEY + "\"}");
        assertSafeFailure("SerpApi HTTP Error: 429 (rate limited or out of searches)");
    }

    @Test
    public void shouldRejectAnErrorInA200ResponseWithoutEchoingIt() {
        respond(200, "{\"organic_results\":[],\"error\":\"Rejected " + KEY + "\"}");
        assertSafeFailure("SerpApi returned a search error");
    }

    @Test
    public void shouldDiscardParserErrorsThatCanQuoteTheKey() {
        respond(200, "{\"malformed " + KEY + "\"");
        assertSafeFailure("Invalid SerpApi search response");
    }

    @Test
    public void shouldDiscardTransportErrorsAndTheirCauses() {
        server.createContext("/search.json", exchange -> {
            exchange.sendResponseHeaders(200, 100);
            exchange.close();
        });

        SearchException exception = assertThrows(SearchException.class, () -> provider.search(request("q")));
        assertTrue(exception.getMessage().startsWith("SerpApi search request failed ("));
        assertNoKey(exception);
    }

    @Test
    public void shouldNotFollowRedirects() {
        AtomicInteger redirected = new AtomicInteger();
        server.createContext("/redirected", exchange -> {
            redirected.incrementAndGet();
            writeResponse(exchange, 200, EMPTY);
        });
        server.createContext("/search.json", exchange -> {
            exchange.getResponseHeaders().set("Location", "/redirected?" + exchange.getRequestURI().getRawQuery());
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });

        assertSafeFailure("SerpApi HTTP Error: 302");
        assertEquals(0, redirected.get());
    }

    @Test
    public void shouldUseTheSuppliedProxyWithoutFollowingRedirectsOrRunningInterceptors() {
        AtomicInteger redirected = new AtomicInteger();
        server.createContext("/redirected", exchange -> {
            redirected.incrementAndGet();
            writeResponse(exchange, 200, EMPTY);
        });
        server.createContext("/search.json", exchange -> {
            sent.set(HttpUrl.get(exchange.getRequestURI().toASCIIString()));
            exchange.getResponseHeaders().set("Location", "http://serpapi.invalid/redirected");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        OkHttpClient custom = CLIENT.newBuilder()
            .proxy(new Proxy(Proxy.Type.HTTP, server.getAddress()))
            .addInterceptor(chain -> { throw new AssertionError("Application interceptor saw the request"); })
            .addNetworkInterceptor(chain -> { throw new AssertionError("Network interceptor saw the request"); })
            .build();
        provider = new SerpApiSearchProvider(KEY, HttpUrl.get("http://serpapi.invalid/search.json"), custom);

        assertSafeFailure("SerpApi HTTP Error: 302");
        assertEquals("serpapi.invalid", sent.get().host());
        assertEquals(0, redirected.get());
    }

    private void assertSafeFailure(String message) {
        SearchException exception = assertThrows(SearchException.class, () -> provider.search(request("q")));
        assertEquals(message, exception.getMessage());
        assertNoKey(exception);
    }

    private static void assertNoKey(SearchException exception) {
        assertNull(exception.getCause());
        StringWriter trace = new StringWriter();
        exception.printStackTrace(new PrintWriter(trace));
        assertFalse(trace.toString().contains(KEY));
        assertFalse(trace.toString().contains("api_key="));
    }

    private void respond(int status, String body) {
        server.createContext("/search.json", exchange -> {
            sent.set(endpoint.resolve(exchange.getRequestURI().toASCIIString()));
            method.set(exchange.getRequestMethod());
            writeResponse(exchange, status, body);
        });
    }

    private static void writeResponse(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        try {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        } finally {
            exchange.close();
        }
    }

    private static SearchRequest request(String query) {
        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        return request;
    }
}
