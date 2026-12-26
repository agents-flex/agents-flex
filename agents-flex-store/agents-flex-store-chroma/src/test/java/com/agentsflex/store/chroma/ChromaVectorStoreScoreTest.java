/*
 * Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */
package com.agentsflex.store.chroma;

import com.google.gson.Gson;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;

public class ChromaVectorStoreScoreTest {

    @Test
    public void shouldReadDistanceSpaceOfEveryChromaVersion() {
        // Chroma 1.x
        assertSpace("l2", "{'metadata':null,'configuration_json':{'hnsw':{'space':'l2'},'spann':null}}");
        assertSpace("cosine", "{'metadata':null,'configuration_json':{'hnsw':{'space':'cosine'},'spann':null}}");
        assertSpace("ip", "{'metadata':null,'configuration_json':{'hnsw':null,'spann':{'space':'ip'}}}");
        // Chroma 0.5.x / 0.6.x：只有 metadata 反映实际距离类型
        assertSpace("l2", "{'metadata':null,'configuration_json':{'hnsw_configuration':{'space':'l2'}}}");
        assertSpace("cosine", "{'metadata':{'hnsw:space':'cosine'},"
            + "'configuration_json':{'hnsw_configuration':{'space':'l2'}}}");
        // 从 0.6.x 升级到 1.x 的集合
        assertSpace("cosine", "{'metadata':{'hnsw:space':'cosine'},"
            + "'configuration_json':{'hnsw':{'space':'l2'},'spann':null}}");
        assertSpace("l2", "{}");
    }

    @Test
    public void shouldConvertDistanceToScore() {
        assertEquals(1f, ChromaVectorStore.toScore(0, "cosine"), 0f);
        assertEquals(0.6f, ChromaVectorStore.toScore(0.4, "cosine"), 0.0001f);
        assertEquals(0f, ChromaVectorStore.toScore(1.5, "cosine"), 0f);
        assertEquals(1f, ChromaVectorStore.toScore(-0.2, "ip"), 0f);
        assertEquals(1f, ChromaVectorStore.toScore(0, "l2"), 0f);
        assertEquals(0.5f, ChromaVectorStore.toScore(1, "l2"), 0f);
        assertEquals(0.01f, ChromaVectorStore.toScore(99, "l2"), 0.0001f);
    }

    @SuppressWarnings("unchecked")
    private void assertSpace(String expected, String collectionJson) {
        Map<String, Object> collection = new Gson().fromJson(collectionJson, Map.class);
        assertEquals(expected, ChromaVectorStore.distanceSpace(collection));
    }
}
