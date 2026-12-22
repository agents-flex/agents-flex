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
package com.agentsflex.websearch.tinyfish;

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
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Web search provider backed by the TinyFish Search API.
 * <p>
 * One call returns one page of ranked results and the API has no count parameter, so results are cut
 * to {@link SearchRequest#getMaxResults()}. {@code allowedDomains} and {@code blockedDomains} are sent as
 * {@code include_domains} and {@code exclude_domains}. No location or language is sent, so TinyFish uses
 * its US/English default.
 *
 * @see <a href="https://docs.tinyfish.ai/tinysearch/api/search">TinyFish Search API</a>
 */
public class TinyFishSearchProvider implements SearchProvider {

    private static final String BASE_URL = "https://api.search.tinyfish.ai/";
    private static final int MAX_QUERY_CHARS = 2000;
    private static final int MAX_DOMAIN_FILTER_CHARS = 1000;

    private final String apiKey;
    private final OkHttpClient httpClient;

    public TinyFishSearchProvider(String apiKey) {
        this(apiKey, OkHttpClientUtil.buildDefaultClient());
    }

    public TinyFishSearchProvider(String apiKey, OkHttpClient httpClient) {
        if (StringUtil.noText(apiKey)) {
            throw new IllegalArgumentException("TinyFish apiKey must not be null or blank");
        }
        String key = apiKey.trim();
        // OkHttp echoes an invalid header value, key included, in its exception.
        for (int i = 0; i < key.length(); i++) {
            if (key.charAt(i) <= 32 || key.charAt(i) >= 127) {
                throw new IllegalArgumentException("TinyFish apiKey contains invalid characters");
            }
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("OkHttpClient must not be null");
        }
        this.apiKey = key;
        OkHttpClient.Builder builder = httpClient.newBuilder()
            .followRedirects(false).followSslRedirects(false);
        if (httpClient.callTimeoutMillis() == 0) {
            builder.callTimeout(30, TimeUnit.SECONDS);
        }
        this.httpClient = builder.build();
    }

    @Override
    public List<SearchResult> search(SearchRequest request) {
        if (request == null || StringUtil.noText(request.getQuery())) {
            throw new IllegalArgumentException("query keyword is null or blank.");
        }
        if (request.getQuery().codePointCount(0, request.getQuery().length()) > MAX_QUERY_CHARS) {
            throw new IllegalArgumentException("query must be at most " + MAX_QUERY_CHARS + " characters");
        }
        String include = joinDomains(request.getAllowedDomains());
        String exclude = joinDomains(request.getBlockedDomains());
        if (length(include) + length(exclude) > MAX_DOMAIN_FILTER_CHARS) {
            throw new IllegalArgumentException("allowedDomains and blockedDomains together must be at most "
                + MAX_DOMAIN_FILTER_CHARS + " characters");
        }

        HttpUrl.Builder url = HttpUrl.get(BASE_URL).newBuilder().addQueryParameter("query", request.getQuery());
        if (include != null) url.addQueryParameter("include_domains", include);
        if (exclude != null) url.addQueryParameter("exclude_domains", exclude);
        Request httpRequest = new Request.Builder()
            .url(url.build())
            .header("Accept", "application/json")
            .header("X-API-Key", apiKey)
            .header("User-Agent", "agents-flex")
            .header("X-TF-Client-Name", "agents-flex")
            .get()
            .build();

        String failure = "TinyFish search failed";
        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                failure = "TinyFish Search HTTP Error: " + response.code() + hint(response.code());
                throw new SearchException(failure);
            }
            ResponseBody body = response.body();
            JSONObject root = body == null ? null : JSON.parseObject(body.string());
            if (root == null || !(root.get("results") instanceof JSONArray)) {
                failure = "Invalid TinyFish search response";
                throw new SearchException(failure);
            }
            return parse((JSONArray) root.get("results"), request.getMaxResults());
        } catch (SearchException e) {
            // WebSearchTool logs the full exception, so never keep provider payloads or causes.
            throw new SearchException(failure);
        } catch (Exception e) {
            throw new SearchException(failure + " (" + e.getClass().getSimpleName() + ")");
        }
    }

    private static List<SearchResult> parse(JSONArray items, Integer maxResults) {
        List<SearchResult> results = new ArrayList<>();
        for (Object value : items) {
            if (maxResults != null && results.size() >= maxResults) {
                break;
            }
            if (!(value instanceof JSONObject)) continue;
            JSONObject item = (JSONObject) value;
            if (!(item.get("url") instanceof String)) continue;
            HttpUrl url = HttpUrl.parse(item.getString("url"));
            if (url == null || !url.username().isEmpty() || !url.password().isEmpty()) continue;
            String title = item.get("title") instanceof String && StringUtil.hasText(item.getString("title"))
                ? item.getString("title") : item.getString("url");
            String snippet = item.get("snippet") instanceof String ? item.getString("snippet") : null;
            results.add(SearchResult.builder().title(title).url(item.getString("url")).description(snippet).build());
        }
        return results;
    }

    private static String hint(int code) {
        switch (code) {
            case 401:
                return " (check the TinyFish API key)";
            case 402:
                return " (the TinyFish account has no credits left)";
            case 403:
                return " (refused by TinyFish's upstream search service)";
            case 429:
                return " (rate limited, try again later)";
            default:
                return "";
        }
    }

    private static String joinDomains(List<String> domains) {
        if (domains == null) return null;
        List<String> kept = new ArrayList<>();
        for (String domain : domains) {
            if (StringUtil.noText(domain)) continue;
            String value = domain.trim();
            // Models often pass a URL where a domain is expected.
            HttpUrl url = HttpUrl.parse(value.contains("://") ? value : "https://" + value);
            kept.add(url != null ? url.host() : value);
        }
        return kept.isEmpty() ? null : String.join(",", kept);
    }

    private static int length(String value) {
        return value == null ? 0 : value.length();
    }
}
