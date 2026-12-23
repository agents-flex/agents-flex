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
package com.agentsflex.websearch.searchapi;

import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchProvider;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Web search provider backed by SearchApi's Google Search engine.
 * <p>
 * One call returns one page of up to 10 organic results, cut to {@link SearchRequest#getMaxResults()}.
 * No location or language is sent, so SearchApi uses its US/English default.
 * <p>
 * Google returns many links as opaque {@code google.com/goto} redirects. They are kept, with the site
 * appended to the title, unless {@link #setResolveLinks(boolean)} is on.
 *
 * @see <a href="https://www.searchapi.io/docs/google">SearchApi Google Search API</a>
 */
public class SearchApiSearchProvider implements SearchProvider {

    private static final String BASE_URL = "https://www.searchapi.io/api/v1/search";
    private static final String NO_RESULTS = "Google didn't return any results.";
    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");

    private final String apiKey;
    private final OkHttpClient httpClient;
    private volatile boolean resolveLinks;

    public SearchApiSearchProvider(String apiKey) {
        this(apiKey, OkHttpClientUtil.buildDefaultClient());
    }

    public SearchApiSearchProvider(String apiKey, OkHttpClient httpClient) {
        if (StringUtil.noText(apiKey)) {
            throw new IllegalArgumentException("SearchApi apiKey must not be null or blank");
        }
        String key = apiKey.trim();
        // OkHttp echoes an invalid header value, key included, in its exception.
        for (int i = 0; i < key.length(); i++) {
            if (key.charAt(i) <= 32 || key.charAt(i) >= 127) {
                throw new IllegalArgumentException("SearchApi apiKey contains invalid characters");
            }
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("OkHttpClient must not be null");
        }
        this.apiKey = key;
        OkHttpClient.Builder builder = httpClient.newBuilder()
            .followRedirects(false).followSslRedirects(false);
        if (httpClient.callTimeoutMillis() == 0) {
            // Link resolution can answer after 30 seconds.
            builder.callTimeout(45, TimeUnit.SECONDS);
        }
        this.httpClient = builder.build();
    }

    public boolean isResolveLinks() {
        return resolveLinks;
    }

    /**
     * Whether to replace Google redirect links with the page URL (default {@code false}). It adds one request,
     * which can take 30 seconds, to a search that returned redirects, and may resolve only some of them.
     * The others keep the redirect. {@code WebSearchTool} drops redirects when it filters by allowed domains.
     * A custom {@link OkHttpClient} needs a read timeout above 30 seconds.
     */
    public void setResolveLinks(boolean resolveLinks) {
        this.resolveLinks = resolveLinks;
    }

    @Override
    public List<SearchResult> search(SearchRequest request) {
        if (request == null || StringUtil.noText(request.getQuery())) {
            throw new IllegalArgumentException("query keyword is null or blank.");
        }
        Set<String> allowed = hosts(request.getAllowedDomains());
        Set<String> blocked = hosts(request.getBlockedDomains());
        HttpUrl url = HttpUrl.get(BASE_URL).newBuilder()
            .addQueryParameter("engine", "google")
            .addQueryParameter("q", withSiteOperators(request.getQuery(), allowed, blocked))
            .build();

        JSONObject root = execute(new Request.Builder().url(url).get());
        Object organic = root.get("organic_results");
        if (!(organic instanceof JSONArray) || ((JSONArray) organic).isEmpty()) {
            // A search without hits is a 200 with this error text.
            if (NO_RESULTS.equals(root.get("error"))) return new ArrayList<>();
            // A page can also come back without the list although the query has results, so report that as a failure.
            if (organic == null || root.containsKey("error")) {
                throw new SearchException("SearchApi returned no result list, try again");
            }
        }
        if (!(organic instanceof JSONArray)) {
            throw new SearchException("Invalid SearchApi search response");
        }

        int max = request.getMaxResults() == null ? Integer.MAX_VALUE : request.getMaxResults();
        List<Hit> hits = parse((JSONArray) organic, allowed, blocked, max);
        if (resolveLinks) {
            resolve(hits);
        }
        List<SearchResult> results = new ArrayList<>();
        for (Hit hit : hits) {
            if (results.size() >= max) break;
            // Google's site: operators are not strict, and a resolved link shows its real host only now.
            if (matches(hit.site, allowed, blocked)) {
                results.add(hit.toResult());
            }
        }
        return results;
    }

    /** Runs one keyed request. No failure keeps the provider payload, because WebSearchTool logs the exception. */
    private JSONObject execute(Request.Builder builder) {
        Request request = builder
            .header("Accept", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .header("User-Agent", "agents-flex")
            .build();
        String failure = null;
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                failure = "SearchApi HTTP Error: " + response.code() + hint(response.code());
            } else {
                ResponseBody body = response.body();
                JSONObject root = body == null ? null : JSON.parseObject(body.string());
                if (root != null) return root;
                failure = "Invalid SearchApi search response";
            }
        } catch (Exception e) {
            failure = "SearchApi search failed (" + e.getClass().getSimpleName() + ")";
        }
        throw new SearchException(failure);
    }

    private static List<Hit> parse(JSONArray items, Set<String> allowed, Set<String> blocked, int max) {
        List<Hit> hits = new ArrayList<>();
        int certain = 0;
        boolean usable = items.isEmpty();
        for (Object value : items) {
            if (certain >= max) break;
            if (!(value instanceof JSONObject)) continue;
            JSONObject item = (JSONObject) value;
            HttpUrl link = webUrl(item.get("link"));
            if (link == null) continue;
            usable = true;
            Hit hit = new Hit();
            hit.url = item.getString("link");
            hit.title = text(item, "title");
            hit.snippet = text(item, "snippet");
            hit.redirect = isRedirect(link);
            hit.token = hit.redirect ? text(item, "link_token") : null;
            hit.site = hit.redirect ? host(text(item, "domain")) : link.host();
            // A redirect with an unknown site stays a candidate until it is resolved.
            boolean keep = matches(hit.site, allowed, blocked);
            if (keep) certain++;
            if (keep || (hit.site == null && hit.token != null)) hits.add(hit);
        }
        // Rows without a single web link are a broken answer, not an empty search.
        if (!usable) throw new SearchException("Invalid SearchApi search response");
        return hits;
    }

    /** Sends every redirect of the search in one request. A failure leaves the redirects as they are. */
    private void resolve(List<Hit> hits) {
        JSONArray tokens = new JSONArray();
        for (int i = 0; i < hits.size(); i++) {
            if (hits.get(i).token == null) continue;
            JSONObject entry = new JSONObject();
            entry.put("link_token", hits.get(i).token);
            entry.put("id", String.valueOf(i));
            tokens.add(entry);
        }
        if (tokens.isEmpty()) return;

        JSONObject payload = new JSONObject();
        payload.put("results", tokens);
        HttpUrl url = HttpUrl.get(BASE_URL).newBuilder().addQueryParameter("engine", "google_resolve").build();
        JSONObject root;
        try {
            root = execute(new Request.Builder().url(url).post(RequestBody.create(payload.toJSONString(), JSON_TYPE)));
        } catch (SearchException e) {
            return;
        }
        if (!(root.get("results") instanceof JSONArray)) return;
        for (Object value : (JSONArray) root.get("results")) {
            if (!(value instanceof JSONObject)) continue;
            JSONObject entry = (JSONObject) value;
            HttpUrl link = webUrl(entry.get("link"));
            // An entry that still carries its token was not resolved.
            if (link == null || isRedirect(link) || text(entry, "link_token") != null) continue;
            for (int i = 0; i < hits.size(); i++) {
                Hit hit = hits.get(i);
                if (hit.token != null && String.valueOf(i).equals(String.valueOf(entry.get("id")))) {
                    hit.url = entry.getString("link");
                    hit.site = link.host();
                    hit.redirect = false;
                }
            }
        }
    }

    private static String withSiteOperators(String query, Set<String> allowed, Set<String> blocked) {
        StringBuilder q = new StringBuilder(query.trim());
        List<String> sites = new ArrayList<>();
        for (String domain : allowed) {
            sites.add("site:" + domain);
        }
        if (sites.size() == 1) {
            q.append(' ').append(sites.get(0));
        } else if (!sites.isEmpty()) {
            q.append(" (").append(String.join(" OR ", sites)).append(')');
        }
        for (String domain : blocked) {
            q.append(" -site:").append(domain);
        }
        return q.toString();
    }

    private static boolean matches(String site, Set<String> allowed, Set<String> blocked) {
        if (allowed.isEmpty() && blocked.isEmpty()) return true;
        if (site == null) return false;
        return (allowed.isEmpty() || under(site, allowed)) && !under(site, blocked);
    }

    private static boolean under(String site, Set<String> domains) {
        for (String domain : domains) {
            if (site.equals(domain) || site.endsWith("." + domain)) return true;
        }
        return false;
    }

    private static Set<String> hosts(List<String> domains) {
        Set<String> hosts = new LinkedHashSet<>();
        if (domains == null) return hosts;
        for (String domain : domains) {
            if (StringUtil.noText(domain)) continue;
            String host = host(domain);
            if (host == null) {
                throw new IllegalArgumentException("allowedDomains and blockedDomains must contain domain names");
            }
            hosts.add(host);
        }
        return hosts;
    }

    /** Models often pass a URL or a wildcard where a domain is expected, so all are accepted. */
    private static String host(String value) {
        if (value == null) return null;
        String domain = value.trim().toLowerCase(Locale.ROOT).replaceFirst("^\\*\\.", "").replaceFirst("\\.$", "");
        HttpUrl url = HttpUrl.parse(domain.contains("://") ? domain : "https://" + domain);
        return url == null ? null : url.host();
    }

    private static HttpUrl webUrl(Object value) {
        HttpUrl url = value instanceof String ? HttpUrl.parse((String) value) : null;
        return url == null || !url.username().isEmpty() || !url.password().isEmpty() ? null : url;
    }

    private static boolean isRedirect(HttpUrl url) {
        return under(url.host(), Collections.singleton("google.com")) && "/goto".equals(url.encodedPath());
    }

    private static String text(JSONObject item, String key) {
        return item.get(key) instanceof String && StringUtil.hasText(item.getString(key)) ? item.getString(key) : null;
    }

    private static String hint(int code) {
        switch (code) {
            case 401:
                return " (check the SearchApi API key)";
            case 429:
                return " (rate limited, try again later)";
            default:
                return "";
        }
    }

    private static class Hit {
        private String url;
        private String title;
        private String snippet;
        private String site;
        private String token;
        private boolean redirect;

        private SearchResult toResult() {
            String shown = title == null ? url : title;
            if (redirect && site != null) shown += " (" + site + ")";
            return SearchResult.builder().title(shown).url(url).description(snippet).build();
        }
    }
}
