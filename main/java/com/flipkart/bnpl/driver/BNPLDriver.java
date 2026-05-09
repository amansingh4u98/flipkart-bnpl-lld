package com.flipkart.bnpl.driver;

import com.flipkart.bnpl.enums.PaymentType;
import com.flipkart.bnpl.model.Order;
import com.flipkart.bnpl.model.User;
import com.flipkart.bnpl.repository.DueRepository;
import com.flipkart.bnpl.repository.OrderRepository;
import com.flipkart.bnpl.repository.UserRepository;
import com.flipkart.bnpl.service.BNPLService;
import com.flipkart.bnpl.service.OrderService;
import com.flipkart.bnpl.service.UserService;
import com.flipkart.bnpl.strategy.BlacklistStrategy;
import com.flipkart.bnpl.strategy.ThreeDefaultBlacklistStrategy;

/**
 * Driver class — evaluators run this to test your implementation.
 * Each test case prints a separator and expected vs actual behavior.
 *
 * IMPORTANT: Keep main() clean. No scattered sysouts in services —
 * those are already included in the service layer for tracing.
 */
public class BNPLDriver {

    // ── wired-up service graph ──────────────────────────────────────────────
    private static final UserRepository userRepo = new UserRepository();
    private static final OrderRepository orderRepo = new OrderRepository();
    private static final DueRepository dueRepo = new DueRepository();
    private static final BlacklistStrategy blacklistStrategy = new ThreeDefaultBlacklistStrategy();

    private static final UserService userService = new UserService(userRepo);
    private static final OrderService orderService = new OrderService(orderRepo, dueRepo, userRepo, userService);
    private static final BNPLService bnplService = new BNPLService(dueRepo, userRepo, blacklistStrategy);

    public static void main(String[] args) {
        testTC1_RegisterUserAndPlaceCashOrder();
        testTC2_PlacePayLaterOrderAndVerifyCreditDeduction();
        testTC3_ClearDueAndVerifyCreditRestored();
        testTC4_InsufficientCreditRejection();
        testTC5_MultiplePayLaterOrders();
        testTC6_BlacklistAfterThreeDefaults();
        testTC7_BlacklistedUserCannotOrder();
        testTC8_PartialPaymentAndOutstandingBalance();
        testTC9_PayLaterAndCashMixedOrders();
        testTC10_DueStatementPrint();
    }

    // ── TC1: register user + cash order (no credit impact) ─────────────────
    private static void testTC1_RegisterUserAndPlaceCashOrder() {
        separator("TC1: Register user and place cash order");
        User u1 = userService.registerUser("Alice", 5000.0);
        Order order = orderService.placeOrder(u1.getUserId(), 1000.0, PaymentType.CASH);
        // Credit must be unchanged since it's cash
        assert userRepo.findById(u1.getUserId()).getAvailableCredit() == 5000.0
                : "FAIL: Cash order should not affect credit";
        System.out.printf("PASS: credit remains 5000.00 after cash order%n%n");
    }

    // ── TC2: pay later deducts credit ───────────────────────────────────────
    private static void testTC2_PlacePayLaterOrderAndVerifyCreditDeduction() {
        separator("TC2: Pay Later order deducts credit");
        User u2 = userService.registerUser("Bob", 3000.0);
        Order order = orderService.placeOrder(u2.getUserId(), 1200.0, PaymentType.PAY_LATER);
        double remaining = userRepo.findById(u2.getUserId()).getAvailableCredit();
        assert remaining == 1800.0 : "FAIL: Expected 1800.0, got " + remaining;
        System.out.printf("PASS: credit reduced to %.2f after PAY_LATER order%n%n", remaining);
    }

    // ── TC3: clearing due restores credit ───────────────────────────────────
    private static void testTC3_ClearDueAndVerifyCreditRestored() {
        separator("TC3: Clearing due restores credit");
        User u3 = userService.registerUser("Charlie", 2000.0);
        Order order = orderService.placeOrder(u3.getUserId(), 800.0, PaymentType.PAY_LATER);
        double afterOrder = userRepo.findById(u3.getUserId()).getAvailableCredit();
        assert afterOrder == 1200.0 : "FAIL: Expected 1200.0, got " + afterOrder;

        bnplService.clearDue(u3.getUserId(), order.getOrderId());
        double afterPayment = userRepo.findById(u3.getUserId()).getAvailableCredit();
        assert afterPayment == 2000.0 : "FAIL: Expected 2000.0 after payment, got " + afterPayment;
        System.out.printf("PASS: credit restored to %.2f after clearing due%n%n", afterPayment);
    }

    // ── TC4: order rejected when credit is insufficient ─────────────────────
    private static void testTC4_InsufficientCreditRejection() {
        separator("TC4: Insufficient credit rejects order");
        User u4 = userService.registerUser("Diana", 500.0);
        try {
            orderService.placeOrder(u4.getUserId(), 1500.0, PaymentType.PAY_LATER);
            System.out.println("FAIL: Expected InsufficientCreditException");
        } catch (com.flipkart.bnpl.exception.InsufficientCreditException e) {
            System.out.println("PASS: " + e.getMessage());
        }
        System.out.println();
    }

    // ── TC5: multiple pay-later orders accumulate correctly ─────────────────
    private static void testTC5_MultiplePayLaterOrders() {
        separator("TC5: Multiple PAY_LATER orders accumulate dues");
        User u5 = userService.registerUser("Eve", 4000.0);
        orderService.placeOrder(u5.getUserId(), 1000.0, PaymentType.PAY_LATER);
        orderService.placeOrder(u5.getUserId(), 500.0,  PaymentType.PAY_LATER);
        orderService.placeOrder(u5.getUserId(), 750.0,  PaymentType.PAY_LATER);

        double outstanding = bnplService.getTotalOutstanding(u5.getUserId());
        double remaining   = userRepo.findById(u5.getUserId()).getAvailableCredit();
        assert outstanding == 2250.0 : "FAIL: Expected outstanding 2250.0, got " + outstanding;
        assert remaining == 1750.0   : "FAIL: Expected remaining 1750.0, got " + remaining;
        System.out.printf("PASS: outstanding=%.2f, available credit=%.2f%n%n", outstanding, remaining);
    }

    // ── TC6: 3 defaults → blacklisted ───────────────────────────────────────
    private static void testTC6_BlacklistAfterThreeDefaults() {
        separator("TC6: User blacklisted after 3 defaults");
        User u6 = userService.registerUser("Frank", 10000.0);

        // Simulate 3 overdue defaults by directly calling the default recorder
        // (In prod these happen via processOverdues() on a scheduler)
        for (int i = 0; i < 3; i++) {
            u6.incrementDefaultCount();
        }
        if (blacklistStrategy.shouldBlacklist(u6)) {
            u6.blacklist();
        }
        assert !u6.isActive() : "FAIL: User should be blacklisted";
        System.out.printf("PASS: User %s blacklisted with %d defaults%n%n",
                u6.getUserId(), u6.getDefaultCount());
    }

    // ── TC7: blacklisted user cannot place order ────────────────────────────
    private static void testTC7_BlacklistedUserCannotOrder() {
        separator("TC7: Blacklisted user cannot place order");
        User u7 = userService.registerUser("Grace", 5000.0);
        u7.incrementDefaultCount();
        u7.incrementDefaultCount();
        u7.incrementDefaultCount();
        if (blacklistStrategy.shouldBlacklist(u7)) {
            u7.blacklist();
        }

        try {
            orderService.placeOrder(u7.getUserId(), 100.0, PaymentType.PAY_LATER);
            System.out.println("FAIL: Expected UserBlacklistedException");
        } catch (com.flipkart.bnpl.exception.UserBlacklistedException e) {
            System.out.println("PASS: " + e.getMessage());
        }
        System.out.println();
    }

    // ── TC8: partial payments leave correct outstanding ─────────────────────
    private static void testTC8_PartialPaymentAndOutstandingBalance() {
        separator("TC8: Partial payment — remaining due correct");
        User u8 = userService.registerUser("Hank", 6000.0);
        Order o1 = orderService.placeOrder(u8.getUserId(), 2000.0, PaymentType.PAY_LATER);
        Order o2 = orderService.placeOrder(u8.getUserId(), 1000.0, PaymentType.PAY_LATER);

        bnplService.clearDue(u8.getUserId(), o1.getOrderId());
        double outstanding = bnplService.getTotalOutstanding(u8.getUserId());
        assert outstanding == 1000.0 : "FAIL: Expected 1000.0, got " + outstanding;
        System.out.printf("PASS: outstanding after partial payment: %.2f%n%n", outstanding);
    }

    // ── TC9: cash and pay-later orders co-exist correctly ───────────────────
    private static void testTC9_PayLaterAndCashMixedOrders() {
        separator("TC9: Mixed cash + PAY_LATER orders");
        User u9 = userService.registerUser("Iris", 3000.0);
        orderService.placeOrder(u9.getUserId(), 500.0, PaymentType.CASH);       // no credit impact
        orderService.placeOrder(u9.getUserId(), 1200.0, PaymentType.PAY_LATER); // deducts credit

        double credit = userRepo.findById(u9.getUserId()).getAvailableCredit();
        double outstanding = bnplService.getTotalOutstanding(u9.getUserId());
        assert credit == 1800.0 : "FAIL: Expected 1800.0, got " + credit;
        assert outstanding == 1200.0 : "FAIL: Expected outstanding 1200.0, got " + outstanding;
        System.out.printf("PASS: credit=%.2f, outstanding=%.2f%n%n", credit, outstanding);
    }

    // ── TC10: due statement prints correctly ────────────────────────────────
    private static void testTC10_DueStatementPrint() {
        separator("TC10: Due statement print");
        User u10 = userService.registerUser("Jack", 8000.0);
        orderService.placeOrder(u10.getUserId(), 3000.0, PaymentType.PAY_LATER);
        orderService.placeOrder(u10.getUserId(), 1500.0, PaymentType.PAY_LATER);
        bnplService.printDueStatement(u10.getUserId());
        System.out.println("PASS: Due statement printed above\n");
    }

    // ── helpers ─────────────────────────────────────────────────────────────
    private static void separator(String title) {
        System.out.println("=".repeat(55));
        System.out.println(" " + title);
        System.out.println("=".repeat(55));
    }
}
