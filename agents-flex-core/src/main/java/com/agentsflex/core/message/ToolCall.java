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
package com.agentsflex.core.message;

import com.agentsflex.core.util.Copyable;
import com.agentsflex.core.util.JsonSanitizer;
import com.agentsflex.core.util.Maps;
import com.alibaba.fastjson2.JSON;
import org.slf4j.Logger;

import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class ToolCall implements Serializable, Copyable<ToolCall> {

    private static final long serialVersionUID = 1909268749852728287L;
    private static final Logger log = org.slf4j.LoggerFactory.getLogger(ToolCall.class);

    private String id;
    private transient Integer index;
    private String name;
    private String arguments;
    private Boolean cut;

    public ToolCall() {
    }

    public ToolCall(String id, String name, String arguments) {
        this.id = id;
        this.name = name;
        this.arguments = arguments;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Integer getIndex() {
        return index;
    }

    public void setIndex(Integer index) {
        this.index = index;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getArguments() {
        return arguments;
    }

    public void setArguments(String arguments) {
        this.arguments = arguments;
    }

    /**
     * 模型在写完该调用之前就达到了输出上限，参数可能不完整。
     */
    public Boolean getCut() {
        return cut;
    }

    public void setCut(Boolean cut) {
        this.cut = cut;
    }

    public Map<String, Object> getArgsMap() {
        if (arguments == null || arguments.isEmpty()) {
            throwIfCut(null);
            return null;
        }

        String originalJson = arguments.trim();
        RuntimeException lastException;
        try {
            return JSON.parseObject(originalJson);
        } catch (RuntimeException e) {
            lastException = e;
        }

        String fencedJson = JsonSanitizer.stripMarkdownFences(originalJson);
        if (!fencedJson.equals(originalJson)) {
            try {
                return JSON.parseObject(fencedJson);
            } catch (RuntimeException e) {
                lastException = e;
            }
        }
        throwIfCut(lastException);
        try {
            String sanitizeJson = JsonSanitizer.sanitize(originalJson);
            return JSON.parseObject(sanitizeJson);
        } catch (RuntimeException e) {
            lastException = e;
        }

        String completedJson = JsonSanitizer.completeObject(originalJson);
        Set<String> candidates = new LinkedHashSet<>();
        // 参数以 "{" 开头时，它本身就是（可能被截断的）参数对象，其中的嵌套对象只是字段值，
        // 需要先尝试补全外层对象，避免把内部嵌套对象误当成整个参数返回
        if (originalJson.startsWith("{")) {
            candidates.add(completedJson);
        }
        candidates.addAll(JsonSanitizer.extractObjects(originalJson));
        candidates.add(completedJson);

        for (String candidate : candidates) {
            try {
                return JSON.parseObject(candidate);
            } catch (RuntimeException e) {
                lastException = e;
            }

            try {
                return JSON.parseObject(JsonSanitizer.sanitize(candidate));
            } catch (RuntimeException e) {
                lastException = e;
            }
        }

        log.warn("can not parse tool arguments: {}", originalJson, lastException);
        throw lastException;
    }

    /**
     * 被截断的参数不能补全：{@code {"id":12} 可能原本是 {@code {"id":123}}。
     */
    private void throwIfCut(RuntimeException cause) {
        if (Boolean.TRUE.equals(cut)) {
            throw new IllegalStateException("The model reached its output limit before it finished the arguments of tool \""
                + name + "\". The tool was not run.", cause);
        }
    }

    @Override
    public String toString() {
        return "ToolCall{" +
            "id='" + id + '\'' +
            ", name='" + name + '\'' +
            ", arguments='" + arguments + '\'' +
            '}';
    }

    public String toJsonString() {
        return Maps.of("id", id)
            .set("name", name)
            .set("arguments", arguments)
            .toJSON();
    }

    /**
     * 创建并返回当前对象的副本。
     *
     * @return 一个新的、内容相同但内存独立的对象
     */
    @Override
    public ToolCall copy() {
        ToolCall copy = new ToolCall();
        copy.id = this.id;
        copy.index = this.index;
        copy.name = this.name;
        copy.arguments = this.arguments;
        copy.cut = this.cut;
        return copy;
    }
}
