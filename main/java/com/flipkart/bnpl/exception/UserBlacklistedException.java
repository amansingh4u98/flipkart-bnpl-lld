package com.flipkart.bnpl.exception;

public class UserBlacklistedException extends RuntimeException {
    public UserBlacklistedException(String userId) {
        super("User is blacklisted and cannot place orders: " + userId);
    }
}
