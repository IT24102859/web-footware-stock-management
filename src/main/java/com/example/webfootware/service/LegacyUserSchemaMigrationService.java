package com.example.webfootware.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.SQLException;

@Component
@Order(5)
@RequiredArgsConstructor
public class LegacyUserSchemaMigrationService implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        if (!isSqlServer()) {
            return;
        }

        jdbc.execute("""
                IF COL_LENGTH('dbo.users', 'failed_login_attempts') IS NULL
                BEGIN
                    ALTER TABLE dbo.users
                    ADD failed_login_attempts int NOT NULL
                        CONSTRAINT DF_users_failed_login_attempts DEFAULT (0) WITH VALUES
                END
                """);
    }

    private boolean isSqlServer() {
        try (var connection = jdbc.getDataSource().getConnection()) {
            return connection.getMetaData().getDatabaseProductName().toLowerCase().contains("sql server");
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to identify the database before legacy user migration", exception);
        }
    }
}
