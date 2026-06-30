package com.example.narayanaxa.repository;

import java.util.List;

public interface DatabaseTwoStore {
    void insert(String value);

    List<DemoItem> findRecent();
}
