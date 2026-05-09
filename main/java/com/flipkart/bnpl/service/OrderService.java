package com.flipkart.bnpl.service;

import com.flipkart.bnpl.enums.PaymentType;
import com.flipkart.bnpl.exception.InsufficientCreditException;
import com.flipkart.bnpl.model.Due;
import com.flipkart.bnpl.model.Order;
import com.flipkart.bnpl.model.User;
import com.flipkart.bnpl.repository.DueRepository;
import com.flipkart.bnpl.repository.OrderRepository;
import com.flipkart.bnpl.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;

public class OrderService {

    private static final int DUE_WINDOW_DAYS = 30;

    private final OrderRepository orderRepository;
    private final DueRepository dueRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    private int orderIdCounter = 1;
    private int dueIdCounter = 1;

    public OrderService(OrderRepository orderRepository,
                        DueRepository dueRepository,
                        UserRepository userRepository,
                        UserService userService) {
        this.orderRepository = orderRepository;
        this.dueRepository = dueRepository;
        this.userRepository = userRepository;
        this.userService = userService;
    }

    public Order placeOrder(String userId, double amount, PaymentType paymentType) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Order amount must be positive");
        }

        // Validate user is active (not blacklisted)
        userService.validateActiveUser(userId);
        User user = userRepository.findById(userId);

        if (paymentType == PaymentType.PAY_LATER) {
            if (user.getAvailableCredit() < amount) {
                throw new InsufficientCreditException(userId, amount, user.getAvailableCredit());
            }
            user.deductCredit(amount);
        }

        String orderId = "ORD" + orderIdCounter++;
        Order order = new Order(orderId, userId, amount, paymentType);
        orderRepository.save(order);

        if (paymentType == PaymentType.PAY_LATER) {
            createDue(userId, orderId, amount);
        }

        System.out.printf("[OrderService] Order placed: %s | User: %s | Amount: %.2f | Payment: %s%n",
                orderId, userId, amount, paymentType);
        return order;
    }

    private void createDue(String userId, String orderId, double amount) {
        String dueId = "DUE" + dueIdCounter++;
        LocalDate dueDate = LocalDate.now().plusDays(DUE_WINDOW_DAYS);
        Due due = new Due(dueId, userId, orderId, amount, dueDate);
        dueRepository.save(due);

        System.out.printf("[OrderService] Due created: %s | Amount: %.2f | Due by: %s%n",
                dueId, amount, dueDate);
    }

    public List<Order> getOrdersByUser(String userId) {
        userRepository.findById(userId); // validates user exists
        return orderRepository.findByUserId(userId);
    }
}
