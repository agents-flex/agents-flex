/*
 * Copyright (c) 2023-2026, Agents-Flex (fuhai999@gmail.com).
 * Licensed under the Apache License, Version 2.0.
 */
package com.agentsflex.store.clickhouse;

import com.agentsflex.core.document.Document;
import com.agentsflex.core.store.StoreOptions;
import com.agentsflex.core.store.StoreResult;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Collections;
import java.util.Properties;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * ClickHouse 删除集合的独立集成测试。
 *
 * <p>该用例不依赖 HNSW 向量索引（不同 ClickHouse 版本的 {@code vector_similarity}
 * 参数签名不同），因此可以在任何支持 {@code Array(Float32)} 的服务端版本上运行。</p>
 */
public class ClickHouseVectorStoreCollectionDropTest {

    private String host;
    private int port;
    private String username;
    private String password;
    private String database;
    private String collection;
    private ClickHouseVectorStore store;

    @Before
    public void setUp() {
        Assume.assumeTrue("Enable with -Dagentsflex.clickhouse.integration=true",
            Boolean.getBoolean("agentsflex.clickhouse.integration"));
        host = System.getProperty("agentsflex.clickhouse.host", "127.0.0.1");
        port = Integer.getInteger("agentsflex.clickhouse.port", 8124);
        username = System.getProperty("agentsflex.clickhouse.username", "agentsflex");
        password = System.getProperty("agentsflex.clickhouse.password", "agentsflex");
        database = "af_drop_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        collection = "docs_drop";

        ClickHouseVectorStoreConfig config = new ClickHouseVectorStoreConfig();
        config.setHost(host);
        config.setPort(port);
        config.setUsername(username);
        config.setPassword(password);
        config.setDatabaseName(database);
        config.setDefaultCollectionName(collection);
        config.setVectorDimension(3);
        config.setSimilarity(ClickHouseSimilarity.COSINE);
        config.setAutoCreateVectorIndex(false);
        store = new ClickHouseVectorStore(config);
    }

    @After
    public void tearDown() throws Exception {
        if (database == null) {
            return;
        }
        try (Connection connection = connection("default"); Statement statement = connection.createStatement()) {
            statement.executeUpdate("DROP DATABASE IF EXISTS `" + database + "` SYNC");
        }
    }

    @Test
    public void shouldDropWholeCollectionTable() throws Exception {
        StoreOptions options = StoreOptions.ofCollectionName(collection);
        Document document = Document.of("content");
        document.setId("doc-1");
        document.setVector(new float[]{1, 0, 0});
        document.putMetadata("category", "AI");

        StoreResult stored = store.doStore(Collections.singletonList(document), options);
        assertTrue(stored.toString(), stored.isSuccess());
        assertEquals("table should exist before drop", 1, tableCount(collection));

        StoreResult result = store.deleteCollection(options);
        assertTrue(result.toString(), result.isSuccess());
        assertEquals("table should be dropped", 0, tableCount(collection));

        // 幂等：表已不存在时仍返回成功
        assertTrue(store.deleteCollection(options).isSuccess());
        assertEquals(0, tableCount(collection));
    }

    private long tableCount(String table) throws Exception {
        try (Connection connection = connection(database); Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                 "SELECT count() FROM system.tables WHERE database = '" + database
                     + "' AND name = '" + table + "'")) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private Connection connection(String db) throws Exception {
        Class.forName("com.clickhouse.jdbc.ClickHouseDriver");
        Properties properties = new Properties();
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        return DriverManager.getConnection("jdbc:clickhouse:http://" + host + ':' + port + '/' + db
            + "?jdbc_ignore_unsupported_values=true", properties);
    }
}
