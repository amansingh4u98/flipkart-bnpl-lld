# Flipkart BNPL — Low-Level Design

A Low-Level Design (LLD) implementation of a **Buy Now Pay Later** system for an e-commerce platform like Flipkart. This project demonstrates core object-oriented design principles, design patterns, and clean layered architecture in pure Java — no external frameworks or dependencies.

---

## Motive

The goal of this project is to model a real-world BNPL payment system from a design perspective, as commonly asked in software engineering interviews. It covers:

- Translating business requirements into classes, relationships, and responsibilities
- Applying design patterns (Strategy, Repository) to make the system extensible
- Managing state transitions across Users, Orders, and Dues
- Handling edge cases like insufficient credit, blacklisted users, and overdue payments

---

## Problem Statement

Design a BNPL system where:

1. Users can register with a **credit limit**
2. Users can place orders using **CASH** or **PAY_LATER**
3. PAY_LATER orders deduct from the user's **available credit**
4. Each PAY_LATER order creates a **Due** with a 30-day repayment window
5. When a due is **cleared (paid)**, available credit is restored
6. If a due crosses its deadline without payment, it is marked **DEFAULTED**
7. After **3 defaults**, the user is **blacklisted** and cannot place further orders
8. The system can print a **due statement** for any user

---

## Architecture

The project follows a clean layered architecture:

```
Driver (main / test scenarios)
    │
    ▼
Service Layer  ──────────────────────────────────────────────────────
│  BNPLService      Core business logic: clear dues, process overdues │
│  UserService      User registration and validation                   │
│  OrderService     Order placement, credit deduction, due creation    │
──────────────────────────────────────────────────────────────────────
    │
    ▼
Repository Layer (in-memory HashMap stores)
│  UserRepository / OrderRepository / DueRepository
──────────────────────────────────────────────────────────────────────
    │
    ▼
Model Layer
│  User / Order / Due
──────────────────────────────────────────────────────────────────────
    │
    ▼
Supporting
│  Enums:      PaymentType, UserStatus, OrderStatus, DueStatus
│  Exceptions: InsufficientCreditException, UserBlacklistedException,
│              UserNotFoundException, OrderNotFoundException
│  Strategy:   BlacklistStrategy, ThreeDefaultBlacklistStrategy
```

---

## Project Structure

```
flipkart-bnpl-lld/
└── main/
    └── java/
        └── com/flipkart/bnpl/
            ├── driver/
            │   └── BNPLDriver.java              ← Entry point & test scenarios
            ├── model/
            │   ├── User.java
            │   ├── Order.java
            │   └── Due.java
            ├── service/
            │   ├── BNPLService.java
            │   ├── UserService.java
            │   └── OrderService.java
            ├── repository/
            │   ├── UserRepository.java
            │   ├── OrderRepository.java
            │   └── DueRepository.java
            ├── enums/
            │   ├── PaymentType.java
            │   ├── UserStatus.java
            │   ├── OrderStatus.java
            │   └── DueStatus.java
            ├── exception/
            │   ├── InsufficientCreditException.java
            │   ├── UserBlacklistedException.java
            │   ├── UserNotFoundException.java
            │   └── OrderNotFoundException.java
            └── strategy/
                ├── BlacklistStrategy.java
                └── ThreeDefaultBlacklistStrategy.java
```

---

## Core Concepts

### User
- Has a `creditLimit` (total allowed) and `availableCredit` (currently usable)
- Status is either `ACTIVE` or `BLACKLISTED`
- Tracks `defaultCount` for blacklist threshold checks

### Order
- Linked to a user; has a `PaymentType` — `CASH` or `PAY_LATER`
- `CASH` orders have no credit impact
- `PAY_LATER` orders deduct from `availableCredit` and generate a `Due`

### Due
- Created for every PAY_LATER order with a 30-day `dueDate`
- Status: `PENDING` → `PAID` (on clearDue) or `DEFAULTED` (on processOverdues)
- Clearing a due restores the corresponding credit to the user

### Blacklist Strategy (Strategy Pattern)
- `BlacklistStrategy` interface decouples the blacklist rule from the core service
- `ThreeDefaultBlacklistStrategy` blacklists a user after 3 defaults
- Swap in a new strategy (e.g., `OneStrikeBlacklistStrategy`) without touching service code

---

## Design Patterns Used

| Pattern    | Where                                                              |
|------------|--------------------------------------------------------------------|
| Strategy   | `BlacklistStrategy` / `ThreeDefaultBlacklistStrategy`             |
| Repository | `UserRepository`, `OrderRepository`, `DueRepository`              |
| Service Layer | `BNPLService`, `UserService`, `OrderService`                   |

---

## How to Run

### Prerequisites
- Java JDK 8 or higher installed
- Verify: `java -version`

### Compile

```bash
# From the project root: flipkart-bnpl-lld/
mkdir -p bin
find main/java -name "*.java" | xargs javac -d bin
```

### Run

```bash
java -cp bin com.flipkart.bnpl.driver.BNPLDriver
```

---

## Test Scenarios (BNPLDriver)

The driver runs 10 end-to-end scenarios:

| # | Scenario                                          |
|---|---------------------------------------------------|
| 1 | CASH order does not affect available credit       |
| 2 | PAY_LATER order deducts available credit          |
| 3 | Clearing a due restores available credit          |
| 4 | Order rejected when available credit is too low   |
| 5 | Multiple PAY_LATER orders accumulate correctly    |
| 6 | User is blacklisted after 3 defaults              |
| 7 | Blacklisted user cannot place new orders          |
| 8 | Partial payments leave correct outstanding amount |
| 9 | Mixed CASH + PAY_LATER orders handled correctly   |
| 10 | Due statement printed with full details           |

---

## Key Business Rules

- Available credit cannot exceed the original credit limit
- A PAY_LATER order requires `availableCredit >= orderAmount`
- Due date = order date + 30 days
- `processOverdues()` must be called to transition overdue dues to `DEFAULTED` and increment `defaultCount`
- Blacklist threshold is configurable via the `BlacklistStrategy` (default: 3 defaults)
- Blacklisted users get a `UserBlacklistedException` on any new order attempt

---

## Extending the System

**Custom blacklist policy** — implement `BlacklistStrategy` and inject it into `BNPLService`:
```java
public class OneStrikeBlacklistStrategy implements BlacklistStrategy {
    public boolean shouldBlacklist(User user) {
        return user.getDefaultCount() >= 1;
    }
}
```

**Persistent storage** — replace the `HashMap`-backed repositories with database-backed implementations without changing any service code (Repository pattern).

**New payment type** — add a value to the `PaymentType` enum and handle it in `OrderService.placeOrder()`.
