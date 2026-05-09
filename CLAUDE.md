# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Run

No build tool (no Maven/Gradle). Compile and run from the project root:

```bash
# Compile
mkdir -p bin && find main/java -name "*.java" | xargs javac -d bin

# Run all scenarios
java -cp bin com.flipkart.bnpl.driver.BNPLDriver
```

Requires Java JDK 8+. There are no unit tests — `BNPLDriver` serves as the test harness with 10 inline scenarios.

## Architecture

Strict layered architecture — dependencies flow one way only: Driver → Service → Repository → Model.

**Service layer** holds all business logic:
- `BNPLService` — core BNPL operations: `clearDue()`, `processOverdues()`, `getTotalOutstanding()`, `printDueStatement()`
- `OrderService` — order placement, credit validation, due creation (30-day window)
- `UserService` — registration, active-user validation (blacklist check)

**Repository layer** is pure in-memory `HashMap` storage. Swapping to a DB-backed implementation requires only replacing the repository class — no service changes needed.

**Strategy pattern** governs blacklisting: `BNPLService` depends on the `BlacklistStrategy` interface, not the concrete `ThreeDefaultBlacklistStrategy`. Inject a different strategy to change the threshold without touching service code.

## Key Invariants

- `processOverdues()` must be called explicitly to transition overdue dues to `DEFAULTED` and increment `defaultCount` — it does not run automatically.
- `availableCredit` is always `<= creditLimit`; clearing a due restores credit up to that cap.
- PAY_LATER orders fail with `InsufficientCreditException` if `availableCredit < orderAmount`; blacklisted users fail with `UserBlacklistedException` before credit is even checked.
- IDs are auto-generated counters: `USR1, USR2...` for users, `ORD1, ORD2...` for orders, `DUE1, DUE2...` for dues.
