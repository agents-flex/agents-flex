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
package com.agentsflex.core.store.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;

/**
 * 根据 JDBC 驱动报告的数据库产品名选择建表类型和服务器时钟。
 */
public enum JdbcStoreDialect {
    STANDARD("BLOB", "BOOLEAN", "SELECT CURRENT_TIMESTAMP"),
    MYSQL("LONGBLOB", "BOOLEAN", "SELECT UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000"),
    POSTGRESQL("BYTEA", "BOOLEAN", "SELECT CURRENT_TIMESTAMP"),
    DAMENG("BLOB", "BIT", "SELECT CURRENT_TIMESTAMP"),
    ORACLE("BLOB", "NUMBER(1)", "SELECT CURRENT_TIMESTAMP FROM DUAL");

    private final String binaryType;
    private final String flagType;
    private final String timeQuery;

    JdbcStoreDialect(String binaryType, String flagType, String timeQuery) {
        this.binaryType = binaryType;
        this.flagType = flagType;
        this.timeQuery = timeQuery;
    }

    public String getBinaryType() {
        return binaryType;
    }

    public String getFlagType() {
        return flagType;
    }

    public String getTimeQuery() {
        return timeQuery;
    }

    public static JdbcStoreDialect from(String productName) {
        String name = productName == null ? "" : productName.toLowerCase(Locale.ROOT);
        if (name.contains("mysql")) return MYSQL;
        if (name.contains("postgresql")) return POSTGRESQL;
        if (name.startsWith("dm dbms") || name.contains("dameng")) return DAMENG;
        if (name.contains("oracle")) return ORACLE;
        return STANDARD;
    }

    /** 从同一连接读取数据库时钟。MySQL 直接返回纪元毫秒，避免驱动按 JVM 默认时区解读时间。 */
    public static long currentTimeMillis(Connection connection) throws SQLException {
        JdbcStoreDialect dialect = from(connection.getMetaData().getDatabaseProductName());
        try (PreparedStatement statement = connection.prepareStatement(dialect.timeQuery);
             ResultSet row = statement.executeQuery()) {
            if (!row.next()) throw new IllegalStateException("Database did not return current time");
            return dialect == MYSQL ? row.getLong(1) : row.getTimestamp(1).getTime();
        }
    }
}
