package com.flipkart.bnpl.repository;

import com.flipkart.bnpl.enums.DueStatus;
import com.flipkart.bnpl.model.Due;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DueRepository {

    private final Map<String, Due> store = new HashMap<>();

    public void save(Due due) {
        store.put(due.getDueId(), due);
    }

    public List<Due> findByUserId(String userId) {
        return store.values().stream()
                .filter(d -> d.getUserId().equals(userId))
                .collect(Collectors.toList());
    }

    public List<Due> findPendingByUserId(String userId) {
        return store.values().stream()
                .filter(d -> d.getUserId().equals(userId) && d.getStatus() == DueStatus.PENDING)
                .collect(Collectors.toList());
    }

    public List<Due> findAll() {
        return new ArrayList<>(store.values());
    }

    public Due findByOrderId(String orderId) {
        return store.values().stream()
                .filter(d -> d.getOrderId().equals(orderId))
                .findFirst()
                .orElse(null);
    }
}
