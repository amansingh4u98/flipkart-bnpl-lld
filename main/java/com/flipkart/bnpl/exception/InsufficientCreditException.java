package com.flipkart.bnpl.exception;

public class InsufficientCreditException extends RuntimeException {
    public InsufficientCreditException(String userId, double required, double available) {
        super(String.format("Insufficient credit for user %s. Required: %.2f, Available: %.2f",
                userId, required, available));
    }
}
