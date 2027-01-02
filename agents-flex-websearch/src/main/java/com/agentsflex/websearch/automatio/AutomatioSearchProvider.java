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
package com.agentsflex.websearch.automatio;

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
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Web search provider backed by the Automatio web search API.
 * <p>
 * The API returns one page of about ten results, so {@link SearchRequest#getMaxResults()} is applied here.
 * It has no domain parameters: {@code allowedDomains} and {@code blockedDomains} are added to the query as
 * {@code site:} and {@code -site:} operators, and results are checked against them again.
 *
 * @see <a href="https://automatio.ai/api-docs">Automatio API</a>
 */
public class AutomatioSearchProvider implements SearchProvider {

    private static final String BASE_URL = "https://automatio.ai/api/v1/tools/web_search";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json");
    private static final int CALL_TIMEOUT_SECONDS = 60;

    private final String apiKey;
    private final OkHttpClient httpClient;
    private String country;
    private String language;

    public AutomatioSearchProvider(String apiKey) {
        this(apiKey, OkHttpClientUtil.buildDefaultClient());
    }

    public AutomatioSearchProvider(String apiKey, OkHttpClient httpClient) {
        if (StringUtil.noText(apiKey)) {
            throw new IllegalArgumentException("Automatio apiKey must not be null or blank");
        }
        String key = apiKey.trim();
        // OkHttp echoes an invalid header value, key included, in its exception.
        for (int i = 0; i < key.length(); i++) {
            if (key.charAt(i) <= 32 || key.charAt(i) >= 127) {
                throw new IllegalArgumentException("Automatio apiKey contains invalid characters");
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

    public String getCountry() {
        return country;
    }

    /**
     * Two-letter country code for searches tied to a place, such as {@code de}. Leave it unset for other searches.
     */
    public void setCountry(String country) {
        this.country = country;
    }

    public String getLanguage() {
        return language;
    }

    /**
     * Two-letter language code of the results, such as {@code zh}.
     */
    public void setLanguage(String language) {
        this.language = language;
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

        JSONObject payload = new JSONObject();
        payload.put("query", withSiteOperators(request.getQuery().trim(), allowed, blocked));
        if (StringUtil.hasText(country)) {
            payload.put("country", country.trim());
        }
        if (StringUtil.hasText(language)) {
            payload.put("language", language.trim());
        }

        Request httpRequest = new Request.Builder()
            .url(BASE_URL)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .header("User-Agent", "agents-flex")
            .post(RequestBody.create(payload.toJSONString(), JSON_MEDIA_TYPE))
            .build();

        // WebSearchTool logs the exception and shows its message to the model, so messages carry the status or
        // the exception type only, never the response body or the cause.
        String body;
        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                throw new SearchException("Automatio Search HTTP Error: " + response.code() + hint(response.code()));
            }
            ResponseBody responseBody = response.body();
            body = responseBody == null ? "" : responseBody.string();
        } catch (SearchException e) {
            throw e;
        } catch (Exception e) {
            throw new SearchException("Automatio search failed (" + e.getClass().getSimpleName() + ")");
        }
        return parse(results(body), allowed, blocked, max);
    }

    private static JSONArray results(String body) {
        try {
            JSONObject root = JSON.parseObject(body);
            Object data = root == null ? null : root.get("data");
            Object results = data instanceof JSONObject ? ((JSONObject) data).get("results") : null;
            if (results instanceof JSONArray) {
                return (JSONArray) results;
            }
        } catch (RuntimeException ignored) {
            // The parser message can quote the response body.
        }
        throw new SearchException("Invalid Automatio search response");
    }

    private static List<SearchResult> parse(JSONArray items, Set<String> allowed, Set<String> blocked, int max) {
        List<SearchResult> results = new ArrayList<>();
        for (Object value : items) {
            if (!(value instanceof JSONObject)) {
                continue;
            }
            JSONObject item = (JSONObject) value;
            String url = item.getString("url");
            HttpUrl parsed = url == null ? null : HttpUrl.parse(url);
            if (parsed == null || (!allowed.isEmpty() && !under(parsed.host(), allowed)) || under(parsed.host(), blocked)) {
                continue;
            }
            String title = item.getString("title");
            SearchResult result = new SearchResult();
            result.setTitle(StringUtil.hasText(title) ? title : url);
            result.setUrl(url);
            result.setDescription(item.getString("description"));
            if (StringUtil.hasText(item.getString("date"))) {
                result.putMetadata("date", item.getString("date"));
            }
            results.add(result);
            if (results.size() == max) {
                break;
            }
        }
        return results;
    }

    private static String withSiteOperators(String query, Set<String> allowed, Set<String> blocked) {
        StringBuilder q = new StringBuilder(query);
        if (allowed.size() == 1) {
            q.append(" site:").append(allowed.iterator().next());
        } else if (!allowed.isEmpty()) {
            q.append(" (site:").append(String.join(" OR site:", allowed)).append(')');
        }
        for (String domain : blocked) {
            q.append(" -site:").append(domain);
        }
        return q.toString();
    }

    private static Set<String> hosts(List<String> domains) {
        if (domains == null) {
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
            hosts.add(url.host());
        }
        return hosts;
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
                return " (check the Automatio API key)";
            case 402:
                return " (the Automatio account has no credits left, or the key has used its budget)";
            case 403:
                return " (the Automatio API key may not use web search)";
            case 429:
                return " (rate limited, try again later)";
            default:
                return "";
        }
    }
}
