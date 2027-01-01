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
package com.agentsflex.websearch.serpapi;

import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchProvider;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.Authenticator;
import okhttp3.CookieJar;
import okhttp3.EventListener;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Web search provider backed by SerpApi's Google Light engine.
 *
 * @see <a href="https://serpapi.com/google-light-api">SerpApi Google Light Search API</a>
 */
public class SerpApiSearchProvider implements SearchProvider {

    private static final HttpUrl BASE_URL = HttpUrl.get("https://serpapi.com/search.json");
    private static final String NO_RESULTS = "hasn't returned any results";

    private final String apiKey;
    private final HttpUrl endpoint;
    private final OkHttpClient httpClient;
    private volatile String gl;
    private volatile String hl;

    public SerpApiSearchProvider(String apiKey) {
        this(apiKey, OkHttpClientUtil.buildDefaultClient());
    }

    /**
     * Uses the client's connection settings, but disables redirects and hooks that could expose the keyed URL.
     */
    public SerpApiSearchProvider(String apiKey, OkHttpClient httpClient) {
        this(apiKey, BASE_URL, httpClient);
    }

    SerpApiSearchProvider(String apiKey, HttpUrl endpoint, OkHttpClient httpClient) {
        if (StringUtil.noText(apiKey)) {
            throw new IllegalArgumentException("SerpApi apiKey must not be null or blank");
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("OkHttpClient must not be null");
        }
        this.apiKey = apiKey.trim();
        this.endpoint = endpoint;

        Authenticator proxyAuthenticator = httpClient.proxyAuthenticator();
        OkHttpClient.Builder builder = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .eventListener(EventListener.NONE)
            .cache(null)
            .cookieJar(CookieJar.NO_COOKIES)
            .authenticator(Authenticator.NONE)
            // HTTPS proxy CONNECT runs before sending the keyed request.
            .proxyAuthenticator((route, response) -> "CONNECT".equals(response.request().method())
                ? proxyAuthenticator.authenticate(route, response) : null);
        builder.interceptors().clear();
        builder.networkInterceptors().clear();
        if (httpClient.callTimeoutMillis() == 0) {
            builder.callTimeout(30, TimeUnit.SECONDS);
        }
        this.httpClient = builder.build();
    }

    public String getGl() {
        return gl;
    }

    public void setGl(String gl) {
        this.gl = gl;
    }

    public String getHl() {
        return hl;
    }

    public void setHl(String hl) {
        this.hl = hl;
    }

    @Override
    public List<SearchResult> search(SearchRequest request) {
        if (request == null || StringUtil.noText(request.getQuery())) {
            throw new IllegalArgumentException("query keyword is null or blank.");
        }
        int max = request.getMaxResults() == null ? Integer.MAX_VALUE : request.getMaxResults();
        if (max <= 0) {
            return Collections.emptyList();
        }

        Set<String> allowed = hosts(request.getAllowedDomains());
        Set<String> blocked = hosts(request.getBlockedDomains());
        HttpUrl.Builder url = endpoint.newBuilder()
            .addQueryParameter("engine", "google_light")
            .addQueryParameter("q", withSiteOperators(request.getQuery().trim(), allowed, blocked))
            .addQueryParameter("api_key", apiKey);
        String country = gl;
        String language = hl;
        if (StringUtil.hasText(country)) {
            url.addQueryParameter("gl", country.trim());
        }
        if (StringUtil.hasText(language)) {
            url.addQueryParameter("hl", language.trim());
        }
        Request httpRequest = new Request.Builder().url(url.build())
            .header("Accept", "application/json")
            .header("User-Agent", "agents-flex")
            .build();
        return parse(execute(httpRequest), allowed, blocked, max);
    }

    private JSONObject execute(Request request) {
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new SearchException("SerpApi HTTP Error: " + response.code() + hint(response.code()));
            }
            ResponseBody body = response.body();
            return body == null ? null : readJson(body.string());
        } catch (SearchException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            // WebSearchTool logs the exception; the request URL can appear in the cause.
            throw new SearchException("SerpApi search request failed (" + e.getClass().getSimpleName() + ")");
        }
    }

    private static JSONObject readJson(String body) {
        try {
            return JSON.parseObject(body);
        } catch (RuntimeException e) {
            // Parser exceptions can quote the response, which may echo the key.
            throw new SearchException("Invalid SerpApi search response");
        }
    }

    private static List<SearchResult> parse(JSONObject root, Set<String> allowed, Set<String> blocked, int max) {
        if (root == null) {
            throw new SearchException("Invalid SerpApi search response");
        }
        if (root.containsKey("error")) {
            Object error = root.get("error");
            if (error instanceof String && ((String) error).contains(NO_RESULTS)) {
                return Collections.emptyList();
            }
            throw new SearchException("SerpApi returned a search error");
        }
        Object organic = root.get("organic_results");
        if (organic == null) {
            return Collections.emptyList();
        }
        if (!(organic instanceof JSONArray)) {
            throw new SearchException("Invalid SerpApi search response");
        }

        List<SearchResult> results = new ArrayList<>();
        for (Object value : (JSONArray) organic) {
            if (!(value instanceof JSONObject)) {
                continue;
            }
            JSONObject item = (JSONObject) value;
            String link = text(item, "link");
            HttpUrl linkUrl = link == null ? null : HttpUrl.parse(link);
            if (linkUrl == null || !linkUrl.username().isEmpty() || !linkUrl.password().isEmpty()) {
                continue;
            }
            String host = withoutTrailingDot(linkUrl.host());
            if ((!allowed.isEmpty() && !under(host, allowed)) || under(host, blocked)) {
                continue;
            }
            String url = linkUrl.toString();
            String title = text(item, "title");
            SearchResult result = SearchResult.builder().title(title == null ? url : title)
                .url(url).description(text(item, "snippet")).build();
            Object position = item.get("position");
            if (position instanceof Number) {
                result.putMetadata("position", position);
            }
            String date = text(item, "date");
            if (date != null) {
                result.putMetadata("date", date);
            }
            results.add(result);
            if (results.size() == max) {
                break;
            }
        }
        return results;
    }

    private static String text(JSONObject item, String key) {
        Object value = item.get(key);
        return value instanceof String && StringUtil.hasText((String) value) ? (String) value : null;
    }

    private static String withSiteOperators(String query, Set<String> allowed, Set<String> blocked) {
        if (allowed.isEmpty() && blocked.isEmpty()) {
            return query;
        }
        StringBuilder q = new StringBuilder(query);
        if (!allowed.isEmpty()) {
            q.append(allowed.size() > 1 ? " (site:" : " site:").append(String.join(" OR site:", allowed));
            if (allowed.size() > 1) {
                q.append(')');
            }
        }
        for (String domain : blocked) {
            q.append(" -site:").append(domain);
        }
        return q.toString();
    }

    private static Set<String> hosts(List<String> domains) {
        if (domains == null || domains.isEmpty()) {
            return Collections.emptySet();
        }
        Set<String> hosts = new LinkedHashSet<>();
        for (String value : domains) {
            if (StringUtil.noText(value)) {
                continue;
            }
            String domain = value.trim();
            if (domain.startsWith("*.")) {
                domain = domain.substring(2);
            }
            HttpUrl url = HttpUrl.parse(domain.contains("://") ? domain : "https://" + domain);
            if (url == null) {
                throw new IllegalArgumentException("allowedDomains and blockedDomains must contain domain names");
            }
            hosts.add(withoutTrailingDot(url.host()));
        }
        return hosts;
    }

    private static String withoutTrailingDot(String host) {
        return host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
    }

    private static boolean under(String host, Set<String> domains) {
        for (String domain : domains) {
            if (host.equals(domain) || host.endsWith("." + domain)) {
                return true;
            }
        }
        return false;
    }

    private static String hint(int code) {
        switch (code) {
            case 401:
                return " (check the SerpApi API key)";
            case 403:
                return " (check SerpApi account access)";
            case 429:
                return " (rate limited or out of searches)";
            default:
                return "";
        }
    }
}
