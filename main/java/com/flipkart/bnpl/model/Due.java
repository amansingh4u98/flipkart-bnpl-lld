package com.flipkart.bnpl.model;

import com.flipkart.bnpl.enums.DueStatus;

import java.time.LocalDate;

public class Due {

    private final String dueId;
    private final String userId;
    private final String orderId;
    private final double amount;
    private final LocalDate dueDate;
    private DueStatus status;

    public Due(String dueId, String userId, String orderId, double amount, LocalDate dueDate) {
        this.dueId = dueId;
        this.userId = userId;
        this.orderId = orderId;
        this.amount = amount;
        this.dueDate = dueDate;
        this.status = DueStatus.PENDING;
    }

    public String getDueId() { return dueId; }
    public String getUserId() { return userId; }
    public String getOrderId() { return orderId; }
    public double getAmount() { return amount; }
    public LocalDate getDueDate() { return dueDate; }
    public DueStatus getStatus() { return status; }

    public void markPaid() { this.status = DueStatus.PAID; }
    public void markDefaulted() { this.status = DueStatus.DEFAULTED; }

    public boolean isOverdue(LocalDate today) {
        return status == DueStatus.PENDING && today.isAfter(dueDate);
    }

    @Override
    public String toString() {
        return String.format("Due[id=%s, userId=%s, orderId=%s, amount=%.2f, dueDate=%s, status=%s]",
                dueId, userId, orderId, amount, dueDate, status);
    }
}
