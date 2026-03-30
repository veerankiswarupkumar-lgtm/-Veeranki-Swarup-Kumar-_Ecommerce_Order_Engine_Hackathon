# Distributed E-Commerce Order Engine — Hackathon

## Project Overview

A fully-featured, menu-driven CLI application simulating a real-world distributed e-commerce backend engine. Built in Java 21 with no external dependencies, implementing all 20 tasks including concurrency control, transaction rollback, fraud detection, event-driven architecture, and microservice-style separation.

---

## Features Implemented

| # | Task | Status |
|---|------|--------|
| 1 | Product Management (add, view, update stock) | Done |
| 2 | Multi-User Cart System (per-user carts, add/remove/update) | Done |
| 3 | Real-Time Stock Reservation (reserve on add, release on remove) | Done |
| 4 | Concurrency Simulation (thread-safe locking, multiple users same product) | Done |
| 5 | Order Placement Engine (atomic: validate → total → lock → create → clear) | Done |
| 6 | Payment Simulation (30% random failure rate) | Done |
| 7 | Transaction Rollback System (LIFO rollback stack, all-or-nothing) | Done |
| 8 | Order State Machine (CREATED→PENDING_PAYMENT→PAID→SHIPPED→DELIVERED) | Done |
| 9 | Discount & Coupon Engine (bulk discounts + SAVE10, FLAT200 coupons) | Done |
| 10 | Inventory Alert System (low stock + out-of-stock detection) | Done |
| 11 | Order Management (view all, filter by status, search by ID) | Done |
| 12 | Order Cancellation Engine (cancel + restore stock, edge cases) | Done |
| 13 | Return & Refund System (partial return, stock restore, refund calc) | Done |
| 14 | Event-Driven System (ORDER_CREATED, PAYMENT_SUCCESS, INVENTORY_UPDATED) | Done |
| 15 | Inventory Reservation Expiry (background scheduler, auto-release) | Done |
| 16 | Audit Logging System (immutable timestamped logs) | Done |
| 17 | Fraud Detection System (3 orders/min flag, high-value order alert) | Done |
| 18 | Failure Injection System (random failure mode toggle) | Done |
| 19 | Idempotency Handling (prevents duplicate orders on repeated requests) | Done |
| 20 | Microservice Simulation (ProductService, CartService, OrderService, PaymentService) | Done |

---

## Design Approach

### Architecture
```
CLI Layer       → MenuHandler.java
Service Layer   → ProductService, CartService, OrderService, PaymentService, ...
Engine Layer    → OrderPlacementEngine, StateMachineEngine, TransactionManager, ...
Repository Layer→ In-memory ConcurrentHashMap stores
Model Layer     → Product, Cart, Order, User, Coupon
```

### Key Design Decisions

- **Concurrency**: ReentrantLock (fair mode) per product via LockManager — prevents race conditions without blocking unrelated products.
- **Transactions**: Custom TransactionManager with LIFO rollback stack — each step registers its undo action before executing, enabling clean rollback.
- **State Machine**: Explicit transition map in StateMachineEngine — invalid transitions throw CustomException.
- **Events**: BlockingQueue-based EventQueue processed by a daemon thread — events execute in strict order; a failure stops subsequent events.
- **Idempotency**: Per-user idempotency key stored in OrderRepository — duplicate order placements detect and return the existing order.
- **Fraud Detection**: Checks order frequency (3 in 60s) and high-value threshold (Rs.10,000) before confirming any order.
- **Reservation Expiry**: ScheduledExecutorService daemon thread checks for stale reservations every 60 seconds.

---

## Assumptions

1. In-memory storage — data resets on restart (no DB required per hackathon scope).
2. Payment failure rate is 30% by default to demonstrate rollback behavior.
3. Reservation expiry is 10 minutes (configurable in Constants.java).
4. Fraud: 3 orders in 1 minute OR any order >= Rs.10,000 triggers a flag.
5. Bulk discounts (total > Rs.1000, qty > 3) are calculated first, then coupon applied on remainder.
6. Partial returns only allowed on DELIVERED orders.
7. Three pre-seeded users: U1/Alice, U2/Bob, U3/Charlie.

---

## Project Structure

```
src/main/java/com/ecommerce/
├── MainApplication.java
├── cli/MenuHandler.java
├── model/          Product, Cart, CartItem, Order, User, Coupon
├── enums/          OrderStatus
├── service/        ProductService, CartService, OrderService, InventoryService,
│                   PaymentService, CouponService, FraudService, LoggingService
├── engine/         OrderPlacementEngine, StockReservationEngine,
│                   TransactionManager, StateMachineEngine, FailureHandler
├── repository/     ProductRepository, CartRepository, OrderRepository, UserRepository
├── concurrency/    LockManager
├── events/         Event, EventQueue, EventProcessor
├── scheduler/      ReservationExpiryService
├── utils/          IdGenerator, Constants, Validator
└── exception/      CustomException, ExceptionHandler
```

---

## How to Run

### Prerequisites
- Java 21+
- Maven 3.8+

### Build and Run

```bash
# Navigate to project root
cd <YourName>_Ecommerce_Order_Engine_Hackathon

# Build
mvn clean package -q

# Run
java -jar target/ecommerce-order-engine.jar
```

### Quick Demo Flow

```
2.  View Products       -> See 6 pre-loaded products (Laptop, Mouse, Keyboard, ...)
3.  Add to Cart         -> Product ID: P001, Qty: 1
6.  Apply Coupon        -> SAVE10
7.  Place Order         -> Watch atomic flow + payment simulation
9.  View Orders         -> See order status PAID
12. Simulate Concurrent -> Product: P002, Qty: 50, Users: 3 (only 1 succeeds)
13. View Logs           -> Full immutable audit trail
14. Failure Mode        -> Toggle ON, then place another order to see rollback
```

### Configurable Constants (utils/Constants.java)

| Constant | Default | Description |
|---|---|---|
| LOW_STOCK_THRESHOLD | 5 | Units below which low-stock alert fires |
| RESERVATION_EXPIRY_MS | 600000 | Reservation lifetime (10 minutes) |
| BULK_DISCOUNT_THRESHOLD | 1000 | Cart total for 10% auto-discount |
| FRAUD_ORDER_COUNT | 3 | Orders in window to trigger fraud flag |
| FRAUD_WINDOW_MS | 60000 | Fraud detection window (1 minute) |
| FRAUD_HIGH_VALUE | 10000 | High-value order threshold |
| PAYMENT_FAILURE_RATE | 0.3 | Simulated payment failure probability |
