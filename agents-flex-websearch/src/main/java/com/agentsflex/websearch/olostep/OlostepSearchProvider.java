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
package com.agentsflex.websearch.olostep;

import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchProvider;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Web search provider backed by the Olostep Search API.
 * <p>
 * {@link SearchRequest#getMaxResults()} is sent as {@code limit}, which Olostep accepts between 1 and 25, so
 * values outside that range are moved to the nearest limit. {@code allowedDomains} and {@code blockedDomains}
 * are sent as {@code include_domains} and {@code exclude_domains}.
 * <p>
 * Olostep descriptions can hold long page excerpts, so they are cut to 2,000 characters to keep tool results
 * small enough for a model.
 * <p>
 * A search can take 20 seconds or more. A custom {@link OkHttpClient} needs a read timeout that allows for
 * that: the OkHttp default is 10 seconds.
 *
 * @see <a href="https://docs.olostep.com/features/search">Olostep Search API</a>
 */
public class OlostepSearchProvider implements SearchProvider {

    private static final String BASE_URL = "https://api.olostep.com/v1/searches";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json");
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 25;
    private static final int MAX_DESCRIPTION_CHARS = 2000;
    private static final int CALL_TIMEOUT_SECONDS = 60;

    private final String apiKey;
    private final OkHttpClient httpClient;

    public OlostepSearchProvider(String apiKey) {
        this(apiKey, OkHttpClientUtil.buildDefaultClient());
    }

    public OlostepSearchProvider(String apiKey, OkHttpClient httpClient) {
        if (StringUtil.noText(apiKey)) {
            throw new IllegalArgumentException("Olostep apiKey must not be null or blank");
        }
        String key = apiKey.trim();
        // OkHttp echoes an invalid header value, key included, in its exception.
        for (int i = 0; i < key.length(); i++) {
            if (key.charAt(i) <= 32 || key.charAt(i) >= 127) {
                throw new IllegalArgumentException("Olostep apiKey contains invalid characters");
            }
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("OkHttpClient must not be null");
        }
        this.apiKey = key;
        this.httpClient = httpClient.callTimeoutMillis() == 0
            ? httpClient.newBuilder().callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()
            : httpClient;
    }

    @Override
    public List<SearchResult> search(SearchRequest request) {
        if (request == null || StringUtil.noText(request.getQuery())) {
            throw new IllegalArgumentException("query keyword is null or blank.");
        }

        Request httpRequest = new Request.Builder()
            .url(BASE_URL)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .header("User-Agent", "agents-flex")
            .post(RequestBody.create(payload(request).toJSONString(), JSON_MEDIA_TYPE))
            .build();

        // WebSearchTool logs the exception and shows its message to the model, so messages carry the status or
        // the exception type only, never the response body or the cause.
        String body;
        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                throw new SearchException("Olostep Search HTTP Error: " + response.code() + hint(response.code()));
            }
            ResponseBody responseBody = response.body();
            body = responseBody == null ? "" : responseBody.string();
        } catch (SearchException e) {
            throw e;
        } catch (Exception e) {
            throw new SearchException("Olostep search failed (" + e.getClass().getSimpleName() + ")");
        }
        return parse(links(body));
    }

    private static JSONObject payload(SearchRequest request) {
        JSONObject payload = new JSONObject();
        payload.put("query", request.getQuery());
        if (request.getMaxResults() != null) {
            payload.put("limit", Math.max(MIN_LIMIT, Math.min(MAX_LIMIT, request.getMaxResults())));
        }
        putDomains(payload, "include_domains", request.getAllowedDomains());
        putDomains(payload, "exclude_domains", request.getBlockedDomains());
        return payload;
    }

    private static void putDomains(JSONObject payload, String name, List<String> domains) {
        if (domains == null) {
            return;
        }
        List<String> kept = new ArrayList<>();
        for (String domain : domains) {
            if (StringUtil.hasText(domain)) {
                kept.add(domain.trim());
            }
        }
        if (!kept.isEmpty()) {
            payload.put(name, kept);
        }
    }

    private static JSONArray links(String body) {
        try {
            JSONObject root = JSON.parseObject(body);
            Object result = root == null ? null : root.get("result");
            Object links = result instanceof JSONObject ? ((JSONObject) result).get("links") : null;
            if (links instanceof JSONArray) {
                return (JSONArray) links;
            }
        } catch (RuntimeException ignored) {
            // The parser message can quote the response body.
        }
        throw new SearchException("Invalid Olostep search response");
    }

    private static List<SearchResult> parse(JSONArray links) {
        List<SearchResult> results = new ArrayList<>();
        for (Object value : links) {
            if (!(value instanceof JSONObject)) {
                continue;
            }
            JSONObject link = (JSONObject) value;
            String url = link.getString("url");
            if (StringUtil.noText(url)) {
                continue;
            }
            String title = link.getString("title");
            SearchResult result = new SearchResult();
            result.setTitle(StringUtil.hasText(title) ? title : url);
            result.setUrl(url);
            result.setDescription(shorten(link.getString("description")));
            if (StringUtil.hasText(link.getString("published_at"))) {
                result.putMetadata("published_at", link.getString("published_at"));
            }
            results.add(result);
        }
        return results;
    }

    private static String shorten(String text) {
        if (text == null || text.length() <= MAX_DESCRIPTION_CHARS) {
            return text;
        }
        // Do not cut a surrogate pair in half.
        int end = Character.isHighSurrogate(text.charAt(MAX_DESCRIPTION_CHARS - 1))
            ? MAX_DESCRIPTION_CHARS - 1 : MAX_DESCRIPTION_CHARS;
        return text.substring(0, end) + "...";
    }

    private static String hint(int code) {
        switch (code) {
            case 401:
                return " (check the Olostep API key)";
            case 402:
                return " (the Olostep account has no credits left)";
            case 429:
                return " (rate limited, try again later)";
            default:
                return "";
        }
    }
}
