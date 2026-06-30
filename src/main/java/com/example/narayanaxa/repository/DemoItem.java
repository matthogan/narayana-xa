package com.example.narayanaxa.repository;

import java.time.OffsetDateTime;

public record DemoItem(long id, String value, OffsetDateTime createdAt) {
}
