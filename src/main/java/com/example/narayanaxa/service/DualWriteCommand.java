package com.example.narayanaxa.service;

public record DualWriteCommand(String databaseOneValue, String databaseTwoValue, boolean failAfterFirstInsert) {

    public DualWriteCommand {
        databaseOneValue = normalize(databaseOneValue, "databaseOneValue");
        databaseTwoValue = normalize(databaseTwoValue, "databaseTwoValue");
    }

    private static String normalize(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.trim();
    }
}
