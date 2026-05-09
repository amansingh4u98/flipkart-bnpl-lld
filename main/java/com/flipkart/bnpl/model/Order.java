package com.flipkart.bnpl.model;

import com.flipkart.bnpl.enums.OrderStatus;
import com.flipkart.bnpl.enums.PaymentType;

import java.time.LocalDate;

public class Order {

    private final String orderId;
    private final String userId;
    private final double amount;
    private final PaymentType paymentType;
    private OrderStatus status;
    private final LocalDate orderDate;

    public Order(String orderId, String userId, double amount, PaymentType paymentType) {
        this.orderId = orderId;
        this.userId = userId;
        this.amount = amount;
        this.paymentType = paymentType;
        this.status = OrderStatus.PLACED;
        this.orderDate = LocalDate.now();
    }

    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public double getAmount() { return amount; }
    public PaymentType getPaymentType() { return paymentType; }
    public OrderStatus getStatus() { return status; }
    public LocalDate getOrderDate() { return orderDate; }

    public void setStatus(OrderStatus status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("Order[id=%s, userId=%s, amount=%.2f, payment=%s, status=%s, date=%s]",
                orderId, userId, amount, paymentType, status, orderDate);
    }
}
