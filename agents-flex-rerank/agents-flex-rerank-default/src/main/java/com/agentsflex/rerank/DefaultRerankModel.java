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
package com.agentsflex.rerank;

import com.agentsflex.core.document.Document;
import com.agentsflex.core.model.client.AgentsFlexHttpClient;
import com.agentsflex.core.model.rerank.BaseRerankModel;
import com.agentsflex.core.model.rerank.RerankException;
import com.agentsflex.core.model.rerank.RerankOptions;
import com.agentsflex.core.util.Maps;
import com.agentsflex.core.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONPath;

import java.util.*;

public class DefaultRerankModel extends BaseRerankModel<DefaultRerankModelConfig> {

    private AgentsFlexHttpClient agentsFlexHttpClient = AgentsFlexHttpClient.getDefault();

    public DefaultRerankModel(DefaultRerankModelConfig config) {
        super(config);
    }

    public AgentsFlexHttpClient getHttpClient() {
        return agentsFlexHttpClient;
    }

    public void setHttpClient(AgentsFlexHttpClient agentsFlexHttpClient) {
        this.agentsFlexHttpClient = agentsFlexHttpClient;
    }

    @Override
    public List<Document> rerank(String query, List<Document> documents, RerankOptions options) {
        if (documents == null || documents.isEmpty()) {
            return Collections.emptyList();
        }
        if (options == null) {
            options = RerankOptions.DEFAULT;
        }

        DefaultRerankModelConfig config = getConfig();
        String url = config.getEndpoint() + config.getRequestPath();

        Map<String, String> headers = new HashMap<>(2);
        headers.put("Content-Type", "application/json");
        headers.put("Authorization", "Bearer " + config.getApiKey());

        List<String> payloadDocuments = new ArrayList<>(documents.size());
        for (Document document : documents) {
            payloadDocuments.add(document.getContent());
        }

        String payload = Maps.of("model", options.getModelOrDefault(config.getModel()))
            .set("query", query)
            .set("documents", payloadDocuments)
            .toJSON();

        String response = agentsFlexHttpClient.post(url, headers, payload);
        if (StringUtil.noText(response)) {
            throw new RerankException("empty response");
        }

        //{
        //  "model": "Qwen3-Reranker-4B",
        //  "usage": {
        //    "totalTokens": 0,
        //    "promptTokens": 0
        //  },
        //  "results": [
        //    {
        //      "index": 0,
        //      "document": {
        //        "text": "Use pandas: `import pandas as pd; df = pd.read_csv('data.csv')`"
        //      },
        //      "relevance_score": 0.95654296875
        //    },
        //    {
        //      "index": 3,
        //      "document": {
        //        "text": "CSV means Comma Separated Values. Python files can be opened using read() method."
        //      },
        //      "relevance_score": 0.822265625
        //    },
        //    {
        //      "index": 1,
        //      "document": {
        //        "text": "You can read CSV files with numpy.loadtxt()"
        //      },
        //      "relevance_score": 0.310791015625
        //    },
        //    {
        //      "index": 2,
        //      "document": {
        //        "text": "To write JSON files, use json.dump() in Python"
        //      },
        //      "relevance_score": 0.00009608268737792969
        //    }
        //  ]
        //}
        JSONObject jsonObject = JSON.parseObject(response);
        JSONArray results = (JSONArray) JSONPath.eval(jsonObject, config.getResultsJsonPath());

        if (results == null || results.isEmpty()) {
            throw new RerankException("empty results");
        }


        List<Document> ranked = new ArrayList<>(results.size());
        for (int i = 0; i < results.size(); i++) {
            JSONObject result = results.getJSONObject(i);
            String indexKey = config.getIndexJsonKey();
            if (result == null || !result.containsKey(indexKey) || result.get(indexKey) == null) {
                throw new RerankException("rerank result is missing index");
            }
            Integer index = result.getInteger(indexKey);
            if (index == null || index < 0 || index >= documents.size()) {
                throw new RerankException("rerank result index out of bounds: " + result.get(indexKey));
            }
            Document document = documents.get(index);
            document.setScore(result.getFloatValue(config.getScoreJsonKey()));
            ranked.add(document);
        }

        ranked.sort(Comparator.comparingDouble(Document::getScore).reversed());
        return ranked;
    }
}
