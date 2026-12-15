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
package com.agentsflex.websearch.webz;

import com.agentsflex.core.model.client.OkHttpClientUtil;
import com.agentsflex.core.util.StringUtil;
import com.agentsflex.websearch.SearchException;
import com.agentsflex.websearch.SearchProvider;
import com.agentsflex.websearch.SearchRequest;
import com.agentsflex.websearch.SearchResult;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Searches recent news via the Webz.io News Search API. */
public class WebzSearchProvider implements SearchProvider {
    private static final String URL = "https://api.webz.io/api/news/context";
    private static final MediaType JSON_TYPE = MediaType.parse("application/json");

    private final String apiToken;
    private final OkHttpClient httpClient;

    public WebzSearchProvider(String apiToken) {
        this(apiToken, OkHttpClientUtil.buildDefaultClient());
    }

    public WebzSearchProvider(String apiToken, OkHttpClient httpClient) {
        if (StringUtil.noText(apiToken) || !apiToken.matches("[!-~]+")) {
            throw new IllegalArgumentException("Invalid Webz.io API token");
        }
        if (httpClient == null) {
            throw new IllegalArgumentException("OkHttpClient must not be null");
        }
        this.apiToken = apiToken;
        this.httpClient = httpClient.newBuilder().followRedirects(false).build();
    }

    @Override
    public List<SearchResult> search(SearchRequest request) {
        return search(request, Collections.emptyMap());
    }

    /**
     * Accepts additional Webz.io filters such as language, country or published_from.
     * Non-empty domain lists on the request take precedence over matching filter keys.
     */
    public List<SearchResult> search(SearchRequest request, Map<String, ?> filters) {
        String query = request == null ? null : request.getQuery();
        if (StringUtil.noText(query) || query.codePointCount(0, query.length()) > 750
            || query.trim().split("\\s+").length > 100) {
            throw new IllegalArgumentException("A query of up to 750 characters and 100 words is required");
        }
        int count = request.getMaxResults() == null ? 10 : request.getMaxResults();
        if (count < 1 || count > 100) {
            throw new IllegalArgumentException("maxResults must be between 1 and 100");
        }

        JSONObject payload = JSONObject.of("query", query, "k", count);
        JSONObject options = new JSONObject();
        if (filters != null) options.putAll(filters);
        if (request.getAllowedDomains() != null && !request.getAllowedDomains().isEmpty()) {
            options.put("domain", request.getAllowedDomains());
        }
        if (request.getBlockedDomains() != null && !request.getBlockedDomains().isEmpty()) {
            options.put("exclude_domain", request.getBlockedDomains());
        }
        if (!options.isEmpty()) payload.put("filters", options);

        Request httpRequest = new Request.Builder().url(URL)
            .header("Authorization", "Bearer " + apiToken)
            .header("Accept", "application/json")
            .post(RequestBody.create(payload.toJSONString(), JSON_TYPE))
            .build();

        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                throw new SearchException("Webz.io News Search HTTP Error: " + response.code());
            }
            ResponseBody body = response.body();
            JSONObject root = body == null ? null : JSON.parseObject(body.string());
            if (root == null || !(root.get("results") instanceof JSONArray)) {
                throw new SearchException("Invalid Webz.io News Search response");
            }
            return parse(root.getJSONArray("results"), count);
        } catch (IOException | JSONException e) {
            // WebSearchTool logs exceptions and returns their messages to the model.
            throw new SearchException("Failed to read Webz.io News Search response");
        }
    }

    private List<SearchResult> parse(JSONArray items, int count) {
        List<SearchResult> results = new ArrayList<>();
        for (Object value : items) {
            if (!(value instanceof JSONObject)) continue;
            JSONObject item = (JSONObject) value;
            if (!(item.get("article") instanceof JSONObject)) continue;
            JSONObject article = item.getJSONObject("article");
            if (!(article.get("title") instanceof String) || !(article.get("url") instanceof String)) continue;
            String title = article.getString("title");
            String url = article.getString("url");
            if (StringUtil.noText(title) || StringUtil.noText(url)) continue;
            HttpUrl link = HttpUrl.parse(url);
            if (link == null || !link.username().isEmpty() || !link.password().isEmpty()) continue;

            JSONObject chunk = item.get("chunk") instanceof JSONObject ? item.getJSONObject("chunk") : null;
            String excerpt = chunk == null ? null : chunk.getString("text");
            SearchResult result = SearchResult.builder().title(title).url(url)
                .description(StringUtil.hasText(excerpt) ? excerpt : article.getString("summary"))
                .build();
            if (item.get("metadata") instanceof JSONObject) result.putMetadata(item.getJSONObject("metadata"));
            if (item.containsKey("score")) result.putMetadata("score", item.get("score"));
            if (article.containsKey("published_at")) result.putMetadata("published_at", article.get("published_at"));
            results.add(result);
            if (results.size() == count) break;
        }
        return results;
    }
}
