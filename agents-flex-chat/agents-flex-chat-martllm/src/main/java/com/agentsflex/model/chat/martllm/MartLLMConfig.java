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
package com.agentsflex.model.chat.martllm;

import com.agentsflex.core.model.chat.BaseChatConfig;

/**
 * MartLLM chat model configuration.
 * <p>
 * MartLLM serves chat models from many makers (DeepSeek, Qwen, Kimi, GLM, Gemini...)
 * behind one OpenAI-compatible endpoint and one API key.
 * The model id is the maker and the model, for example {@code deepseek/deepseek-v4-flash};
 * {@code GET https://api.martllm.com/v1/models} lists every id (no key needed).
 *
 * @see <a href="https://martllm.com/docs?ref=agent:agents-flex">MartLLM Documentation</a>
 */
public class MartLLMConfig extends BaseChatConfig {

    private static final String DEFAULT_ENDPOINT = "https://api.martllm.com";
    private static final String DEFAULT_REQUEST_PATH = "/v1/chat/completions";

    public MartLLMConfig() {
        setEndpoint(DEFAULT_ENDPOINT);
        setRequestPath(DEFAULT_REQUEST_PATH);
        setProvider("martllm");
    }

}
