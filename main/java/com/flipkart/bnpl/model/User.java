package com.flipkart.bnpl.model;

import com.flipkart.bnpl.enums.UserStatus;

public class User {

    private final String userId;
    private final String name;
    private double creditLimit;
    private double availableCredit;
    private UserStatus status;
    private int defaultCount;

    public User(String userId, String name, double creditLimit) {
        this.userId = userId;
        this.name = name;
        this.creditLimit = creditLimit;
        this.availableCredit = creditLimit;
        this.status = UserStatus.ACTIVE;
        this.defaultCount = 0;
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public double getCreditLimit() { return creditLimit; }
    public double getAvailableCredit() { return availableCredit; }
    public UserStatus getStatus() { return status; }
    public int getDefaultCount() { return defaultCount; }

    public void deductCredit(double amount) {
        this.availableCredit -= amount;
    }

    public void restoreCredit(double amount) {
        this.availableCredit = Math.min(creditLimit, availableCredit + amount);
    }

    public void incrementDefaultCount() {
        this.defaultCount++;
    }

    public void blacklist() {
        this.status = UserStatus.BLACKLISTED;
    }

    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }

    @Override
    public String toString() {
        return String.format("User[id=%s, name=%s, availableCredit=%.2f, status=%s, defaults=%d]",
                userId, name, availableCredit, status, defaultCount);
    }
}
