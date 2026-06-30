package com.example.narayanaxa.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.narayanaxa.repository.DatabaseOneStore;
import com.example.narayanaxa.repository.DatabaseTwoStore;
import com.example.narayanaxa.repository.DemoItem;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DualWriteServiceTest {

    @Test
    void writesToBothStores() {
        RecordingDatabaseOneStore databaseOneStore = new RecordingDatabaseOneStore();
        RecordingDatabaseTwoStore databaseTwoStore = new RecordingDatabaseTwoStore();
        DualWriteService service = new DualWriteService(databaseOneStore, databaseTwoStore);

        service.saveBoth(new DualWriteCommand("one", "two", false));

        assertEquals(List.of("one"), databaseOneStore.values);
        assertEquals(List.of("two"), databaseTwoStore.values);
    }

    @Test
    void simulatedFailureStopsBeforeSecondStore() {
        RecordingDatabaseOneStore databaseOneStore = new RecordingDatabaseOneStore();
        RecordingDatabaseTwoStore databaseTwoStore = new RecordingDatabaseTwoStore();
        DualWriteService service = new DualWriteService(databaseOneStore, databaseTwoStore);

        assertThrows(IllegalStateException.class, () -> service.saveBoth(new DualWriteCommand("one", "two", true)));

        assertEquals(List.of("one"), databaseOneStore.values);
        assertEquals(List.of(), databaseTwoStore.values);
    }

    private static final class RecordingDatabaseOneStore implements DatabaseOneStore {
        private final List<String> values = new ArrayList<>();

        @Override
        public void insert(String value) {
            values.add(value);
        }

        @Override
        public List<DemoItem> findRecent() {
            return List.of();
        }
    }

    private static final class RecordingDatabaseTwoStore implements DatabaseTwoStore {
        private final List<String> values = new ArrayList<>();

        @Override
        public void insert(String value) {
            values.add(value);
        }

        @Override
        public List<DemoItem> findRecent() {
            return List.of();
        }
    }
}
