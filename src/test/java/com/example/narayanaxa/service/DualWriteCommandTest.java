package com.example.narayanaxa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DualWriteCommandTest {

    @Test
    void trimsSubmittedValues() {
        DualWriteCommand command = new DualWriteCommand(" first ", " second ", false);

        assertEquals("first", command.databaseOneValue());
        assertEquals("second", command.databaseTwoValue());
    }

    @Test
    void rejectsBlankValues() {
        assertThrows(IllegalArgumentException.class, () -> new DualWriteCommand(" ", "second", false));
        assertThrows(IllegalArgumentException.class, () -> new DualWriteCommand("first", "", false));
    }
}
