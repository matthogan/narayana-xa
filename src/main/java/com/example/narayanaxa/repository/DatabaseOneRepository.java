package com.example.narayanaxa.repository;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DatabaseOneRepository implements DatabaseOneStore {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseOneRepository(@Qualifier("databaseOneJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void insert(String value) {
        jdbcTemplate.update("INSERT INTO demo.database_one_items (item_value) VALUES (?)", value);
    }

    @Override
    public List<DemoItem> findRecent() {
        return jdbcTemplate.query(
                """
                SELECT id, item_value, created_at
                FROM demo.database_one_items
                ORDER BY id DESC
                LIMIT 10
                """,
                (rs, rowNum) -> new DemoItem(
                        rs.getLong("id"),
                        rs.getString("item_value"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class)));
    }
}
