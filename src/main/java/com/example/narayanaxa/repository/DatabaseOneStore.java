package com.example.narayanaxa.repository;

import java.util.List;

public interface DatabaseOneStore {
    void insert(String value);

    List<DemoItem> findRecent();
}
