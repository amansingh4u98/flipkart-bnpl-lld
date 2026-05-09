package com.flipkart.bnpl.repository;

import com.flipkart.bnpl.exception.UserNotFoundException;
import com.flipkart.bnpl.model.User;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class UserRepository {

    private final Map<String, User> store = new HashMap<>();

    public void save(User user) {
        store.put(user.getUserId(), user);
    }

    public User findById(String userId) {
        return Optional.ofNullable(store.get(userId))
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    public boolean exists(String userId) {
        return store.containsKey(userId);
    }

    public Collection<User> findAll() {
        return store.values();
    }
}
