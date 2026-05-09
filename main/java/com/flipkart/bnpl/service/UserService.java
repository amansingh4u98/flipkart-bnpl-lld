package com.flipkart.bnpl.service;

import com.flipkart.bnpl.exception.UserBlacklistedException;
import com.flipkart.bnpl.model.User;
import com.flipkart.bnpl.repository.UserRepository;

public class UserService {

    private final UserRepository userRepository;
    private int userIdCounter = 1;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User registerUser(String name, double creditLimit) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be blank");
        }
        if (creditLimit <= 0) {
            throw new IllegalArgumentException("Credit limit must be positive");
        }

        String userId = "USR" + userIdCounter++;
        User user = new User(userId, name, creditLimit);
        userRepository.save(user);

        System.out.printf("[UserService] Registered user: %s with credit limit: %.2f%n",
                name, creditLimit);
        return user;
    }

    public User getUser(String userId) {
        return userRepository.findById(userId);
    }

    public void validateActiveUser(String userId) {
        User user = userRepository.findById(userId);
        if (!user.isActive()) {
            throw new UserBlacklistedException(userId);
        }
    }

    public void printUserSummary(String userId) {
        User user = userRepository.findById(userId);
        System.out.println("[UserService] " + user);
    }
}
