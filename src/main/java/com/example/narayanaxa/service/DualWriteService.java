package com.example.narayanaxa.service;

import com.example.narayanaxa.repository.DatabaseOneStore;
import com.example.narayanaxa.repository.DatabaseTwoStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DualWriteService {

    private final DatabaseOneStore databaseOneStore;
    private final DatabaseTwoStore databaseTwoStore;

    public DualWriteService(DatabaseOneStore databaseOneStore, DatabaseTwoStore databaseTwoStore) {
        this.databaseOneStore = databaseOneStore;
        this.databaseTwoStore = databaseTwoStore;
    }

    @Transactional
    public void saveBoth(DualWriteCommand command) {
        databaseOneStore.insert(command.databaseOneValue());
        if (command.failAfterFirstInsert()) {
            throw new IllegalStateException("Simulated failure after database one insert");
        }
        databaseTwoStore.insert(command.databaseTwoValue());
    }
}
