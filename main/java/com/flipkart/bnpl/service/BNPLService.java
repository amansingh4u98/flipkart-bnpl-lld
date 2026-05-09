package com.flipkart.bnpl.service;

import com.flipkart.bnpl.enums.DueStatus;
import com.flipkart.bnpl.model.Due;
import com.flipkart.bnpl.model.User;
import com.flipkart.bnpl.repository.DueRepository;
import com.flipkart.bnpl.repository.UserRepository;
import com.flipkart.bnpl.strategy.BlacklistStrategy;

import java.time.LocalDate;
import java.util.List;

/**
 * Core BNPL service. Handles:
 *   - Clearing dues (repayment)
 *   - Processing overdue defaults
 *   - Blacklist enforcement via strategy pattern
 *
 * Interviewer question: "What design pattern is used for blacklisting?"
 * Answer: Strategy pattern — BlacklistStrategy interface decouples the
 * policy from the service. Swap ThreeDefaultBlacklistStrategy for any
 * other implementation without touching this class.
 */
public class BNPLService {

    private final DueRepository dueRepository;
    private final UserRepository userRepository;
    private final BlacklistStrategy blacklistStrategy;

    public BNPLService(DueRepository dueRepository,
                       UserRepository userRepository,
                       BlacklistStrategy blacklistStrategy) {
        this.dueRepository = dueRepository;
        this.userRepository = userRepository;
        this.blacklistStrategy = blacklistStrategy;
    }

    /**
     * User pays off a specific due by orderId.
     */
    public void clearDue(String userId, String orderId) {
        userRepository.findById(userId); // validate user exists

        Due due = dueRepository.findByOrderId(orderId);
        if (due == null) {
            throw new IllegalArgumentException("No due found for orderId: " + orderId);
        }
        if (!due.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Due does not belong to user: " + userId);
        }
        if (due.getStatus() != DueStatus.PENDING) {
            throw new IllegalStateException("Due is already " + due.getStatus() + " for orderId: " + orderId);
        }

        due.markPaid();

        // Restore credit on payment
        User user = userRepository.findById(userId);
        user.restoreCredit(due.getAmount());

        System.out.printf("[BNPLService] Due cleared: %s | User: %s | Amount: %.2f | Credit restored%n",
                due.getDueId(), userId, due.getAmount());
    }

    /**
     * Processes all overdue pending dues as of today.
     * Call this on a scheduled job or at end-of-day in prod.
     *
     * Interviewer question: "How would you run this in production?"
     * Answer: Scheduled via Spring @Scheduled or a Kafka consumer
     * triggered by a daily event.
     */
    public void processOverdues() {
        LocalDate today = LocalDate.now();
        List<Due> allDues = dueRepository.findAll();

        for (Due due : allDues) {
            if (due.isOverdue(today)) {
                due.markDefaulted();

                User user = userRepository.findById(due.getUserId());
                user.incrementDefaultCount();

                System.out.printf("[BNPLService] Default recorded for user: %s | Due: %s | Amount: %.2f%n",
                        user.getUserId(), due.getDueId(), due.getAmount());

                if (blacklistStrategy.shouldBlacklist(user)) {
                    user.blacklist();
                    System.out.printf("[BNPLService] User BLACKLISTED: %s (defaults: %d)%n",
                            user.getUserId(), user.getDefaultCount());
                }
            }
        }
    }

    /**
     * Returns total outstanding dues for a user.
     */
    public double getTotalOutstanding(String userId) {
        userRepository.findById(userId);
        return dueRepository.findPendingByUserId(userId).stream()
                .mapToDouble(Due::getAmount)
                .sum();
    }

    /**
     * Prints due statement for a user.
     */
    public void printDueStatement(String userId) {
        userRepository.findById(userId);
        List<Due> dues = dueRepository.findByUserId(userId);

        System.out.printf("%n--- Due Statement for user: %s ---%n", userId);
        if (dues.isEmpty()) {
            System.out.println("  No dues.");
        }
        dues.forEach(d -> System.out.printf("  %s%n", d));
        System.out.printf("  Total outstanding: %.2f%n", getTotalOutstanding(userId));
        System.out.println("----------------------------------");
    }
}
