package com.flipkart.bnpl.repository;

import com.flipkart.bnpl.exception.OrderNotFoundException;
import com.flipkart.bnpl.model.Order;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class OrderRepository {

    private final Map<String, Order> store = new HashMap<>();

    public void save(Order order) {
        store.put(order.getOrderId(), order);
    }

    public Order findById(String orderId) {
        return Optional.ofNullable(store.get(orderId))
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    public List<Order> findByUserId(String userId) {
        return store.values().stream()
                .filter(o -> o.getUserId().equals(userId))
                .collect(Collectors.toList());
    }

    public List<Order> findAll() {
        return new ArrayList<>(store.values());
    }
}
