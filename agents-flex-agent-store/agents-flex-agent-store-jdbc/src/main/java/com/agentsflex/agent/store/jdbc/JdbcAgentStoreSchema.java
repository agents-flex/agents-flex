package com.agentsflex.agent.store.jdbc;

import com.agentsflex.core.store.jdbc.JdbcStoreDialect;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * 创建 JDBC Agent Store 所需的可移植基础表结构。
 */
public final class JdbcAgentStoreSchema extends JdbcAgentStoreSupport {
    JdbcAgentStoreSchema(JdbcAgentStoreConfig config) {
        super(config);
    }

    /**
     * 幂等创建全部表和索引，适合测试、开发和应用启动期初始化。
     */
    public void initialize() {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            JdbcStoreDialect dialect = JdbcStoreDialect.from(connection.getMetaData().getDatabaseProductName());
            String id = dialect.varchar(191);
            String number = dialect.getLongType();
            String flag = dialect == JdbcStoreDialect.ORACLE ? dialect.getFlagType() : "BOOLEAN";
            String payload = "payload " + config.binaryColumnType(dialect) + " NOT NULL";
            String version = "version " + number + " NOT NULL";
            dialect.createTableIfAbsent(statement, table("turns"),
                "turn_id " + id + " PRIMARY KEY, " + version + ", status " + dialect.varchar(64) + " NOT NULL, "
                + "next_runnable_at " + number + " NOT NULL, "
                + "cancellation_requested " + flag + " NOT NULL, " + payload);
            dialect.createTableIfAbsent(statement, table("compression_states"),
                "conversation_id " + id + " PRIMARY KEY, " + version + ", " + payload);
            // Usage 按会话和模型作用域隔离，使用独立的版本列进行 CAS 更新。
            dialect.createTableIfAbsent(statement, table("context_usage_states"),
                "conversation_id " + id + " NOT NULL, usage_scope_key " + dialect.varchar(512) + " NOT NULL, "
                + version + ", " + payload + ", PRIMARY KEY (conversation_id, usage_scope_key)");
        } catch (SQLException error) {
            throw failure("initialize JDBC Agent Store schema", error);
        }
    }
}
