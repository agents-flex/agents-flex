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
package com.agentsflex.asynctask.store.jdbc;

import com.zaxxer.hikari.HikariDataSource;
import org.h2.jdbcx.JdbcDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/** 每个测试独占随机表。未指定外部 JDBC URL 时保留原有 H2 测试。 */
final class JdbcTestDatabase implements AutoCloseable {
    private final String prefix = "af_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "_";
    private final DataSource source;
    private boolean initialized;

    JdbcTestDatabase(String h2Url) {
        String url = System.getProperty("jdbc.test.url");
        boolean legacyMysql = url == null && System.getProperty("mysql.test.url") != null;
        if (legacyMysql) url = System.getProperty("mysql.test.url");
        if (url == null) {
            JdbcDataSource h2 = new JdbcDataSource();
            h2.setURL(h2Url);
            source = h2;
        } else {
            HikariDataSource pool = new HikariDataSource();
            pool.setJdbcUrl(url);
            pool.setUsername(legacyMysql ? System.getProperty("mysql.test.user", "root") : System.getProperty("jdbc.test.user"));
            pool.setPassword(System.getenv(legacyMysql ? "MYSQL_TEST_PASSWORD" : "JDBC_TEST_PASSWORD"));
            pool.setMinimumIdle(0);
            pool.setMaximumPoolSize(4);
            source = pool;
        }
    }

    JdbcAsyncTaskStore openStore() {
        JdbcAsyncTaskStoreConfig config = JdbcAsyncTaskStoreConfig.builder(source).tablePrefix(prefix).build();
        config.schema().createIfNotExists();
        initialized = true;
        return config.store();
    }

    @Override
    public void close() throws SQLException {
        try {
            if (initialized) {
                try (Connection c = source.getConnection(); Statement s = c.createStatement()) {
                    s.execute("DROP TABLE " + prefix + "tasks");
                }
            }
        } finally {
            if (source instanceof HikariDataSource) ((HikariDataSource) source).close();
        }
    }
}
