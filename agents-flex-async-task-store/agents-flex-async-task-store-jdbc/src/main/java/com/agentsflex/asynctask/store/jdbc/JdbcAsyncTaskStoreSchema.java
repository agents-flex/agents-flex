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

import com.agentsflex.core.store.jdbc.JdbcStoreDialect;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;

/**
 * 创建 JDBC Store 所需的任务表与调度索引。
 *
 * <p>完整任务对象保存在 payload 中；同时投影状态、时间、优先级和租约字段，
 * 使数据库能够筛选候选任务并通过条件更新完成原子领取。</p>
 */
public final class JdbcAsyncTaskStoreSchema {
    private final JdbcAsyncTaskStoreConfig config;

    JdbcAsyncTaskStoreSchema(JdbcAsyncTaskStoreConfig config) {
        this.config = config;
    }

    /**
     * 幂等创建表和索引，适合应用启动或迁移测试使用。
     */
    public void createIfNotExists() {
        String table = config.getTablePrefix() + "tasks";
        try (Connection connection = config.getDataSource().getConnection(); Statement statement = connection.createStatement()) {
            JdbcStoreDialect dialect = JdbcStoreDialect.from(connection.getMetaData().getDatabaseProductName());
            // 单表同时保存完整快照和调度投影，生产环境也可由迁移工具预建相同结构。
            boolean oracle = dialect == JdbcStoreDialect.ORACLE;
            String number = oracle ? "NUMBER(19)" : "BIGINT";
            String varchar = oracle ? "VARCHAR2" : "VARCHAR";
            String create = "CREATE TABLE " + (oracle ? "" : "IF NOT EXISTS ") + table
                + " (task_id " + varchar + "(191) PRIMARY KEY,version " + number + " NOT NULL,"
                + "status " + varchar + "(32) NOT NULL,priority INTEGER NOT NULL,"
                + "scheduled_submit_at " + number + " NOT NULL,next_query_at " + number + " NOT NULL,"
                + "created_at " + number + " NOT NULL,lease_owner " + varchar + "(191),lease_id " + varchar + "(191),"
                + "lease_until " + number + " NOT NULL,cancellation_requested " + dialect.getFlagType() + " NOT NULL,"
                + "payload " + config.binaryColumnType(dialect) + " NOT NULL)";
            if (!oracle || !oracleTableExists(connection, table)) {
                try {
                    statement.execute(create);
                } catch (SQLException e) {
                    // 同时启动的另一个实例可能已建表。仅在确认同名表存在时忽略 ORA-00955。
                    if (!oracle || e.getErrorCode() != 955 || !oracleTableExists(connection, table)) throw e;
                }
            }
            createIndex(connection, statement, config.getTablePrefix() + "submit_idx", table,
                "status,scheduled_submit_at,priority,lease_until");
            createIndex(connection, statement, config.getTablePrefix() + "query_idx", table,
                "status,next_query_at,lease_until");
        } catch (SQLException error) {
            throw new IllegalStateException("Failed to create async task schema", error);
        }
    }

    private boolean oracleTableExists(Connection connection, String table) throws SQLException {
        String name = table.toUpperCase(Locale.ROOT);
        try (ResultSet tables = connection.getMetaData().getTables(null, connection.getSchema(), name, new String[]{"TABLE"})) {
            // getTables 的表名参数是匹配模式，前缀中的下划线会匹配任意单字符。
            while (tables.next()) {
                if (name.equals(tables.getString("TABLE_NAME"))) return true;
            }
            return false;
        }
    }

    private void createIndex(Connection connection, Statement statement, String name,
                             String table, String columns) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        // PostgreSQL 将未加引号的表名转为小写，Oracle 和 H2 则转为大写。
        String actualTable = table;
        if (metadata.storesUpperCaseIdentifiers()) actualTable = table.toUpperCase(Locale.ROOT);
        else if (metadata.storesLowerCaseIdentifiers()) actualTable = table.toLowerCase(Locale.ROOT);
        if (hasIndex(connection, actualTable, name)) return;
        try {
            statement.execute("CREATE INDEX " + name + " ON " + table + " (" + columns + ")");
        } catch (SQLException e) {
            if (!hasIndex(connection, actualTable, name)) throw e;
        }
    }

    private boolean hasIndex(Connection connection, String table, String name) throws SQLException {
        try (ResultSet indexes = connection.getMetaData().getIndexInfo(
            connection.getCatalog(), connection.getSchema(), table, false, true)) {
            while (indexes.next()) {
                String existing = indexes.getString("INDEX_NAME");
                if (existing != null && existing.equalsIgnoreCase(name)) return true;
            }
            return false;
        }
    }
}
