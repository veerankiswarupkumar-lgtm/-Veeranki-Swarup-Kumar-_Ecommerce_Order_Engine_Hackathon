package com.ecommerce.cli;

import com.ecommerce.engine.FailureHandler;
import com.ecommerce.engine.OrderPlacementEngine;
import com.ecommerce.engine.StockReservationEngine;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.CustomException;
import com.ecommerce.exception.ExceptionHandler;
import com.ecommerce.model.Order;
import com.ecommerce.model.Product;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.*;

import java.util.Collection;
import java.util.Scanner;

public class MenuHandler {
    private final ProductService productService;
    private final CartService cartService;
    private final OrderPlacementEngine orderEngine;
    private final OrderService orderService;
    private final InventoryService inventoryService;
    private final CouponService couponService;
    private final LoggingService logger;
    private final StockReservationEngine stockEngine;
    private final FailureHandler failureHandler;
    private final UserRepository userRepo;
    private final Scanner scanner = new Scanner(System.in);

    private String currentUser = "U1"; // default active user

    public MenuHandler(ProductService productService, CartService cartService,
                       OrderPlacementEngine orderEngine, OrderService orderService,
                       InventoryService inventoryService, CouponService couponService,
                       LoggingService logger, StockReservationEngine stockEngine,
                       FailureHandler failureHandler, UserRepository userRepo) {
        this.productService = productService;
        this.cartService = cartService;
        this.orderEngine = orderEngine;
        this.orderService = orderService;
        this.inventoryService = inventoryService;
        this.couponService = couponService;
        this.logger = logger;
        this.stockEngine = stockEngine;
        this.failureHandler = failureHandler;
        this.userRepo = userRepo;

        seedDemoData();
    }

    private void seedDemoData() {
        try {
            productService.addProduct("1", "Laptop",       45000, 10);
            productService.addProduct("2", "Mouse",          499, 50);
            productService.addProduct("3", "Keyboard",      1299, 30);
            productService.addProduct("4", "Monitor",      12999, 8);
            productService.addProduct("5", "Headphones",    2499, 4);
            productService.addProduct("6", "USB Hub",        599, 3);
        } catch (Exception ignored) {}
    }

    public void start() {
        printBanner();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("Enter choice").trim();
            System.out.println();
            try {
                switch (choice) {
                    case "1"  -> handleAddProduct();
                    case "2"  -> handleViewProducts();
                    case "3"  -> handleAddToCart();
                    case "4"  -> handleRemoveFromCart();
                    case "5"  -> handleViewCart();
                    case "6"  -> handleApplyCoupon();
                    case "7"  -> handlePlaceOrder();
                    case "8"  -> handleCancelOrder();
                    case "9"  -> handleViewOrders();
                    case "10" -> handleLowStockAlert();
                    case "11" -> handleReturnProduct();
                    case "12" -> handleSimulateConcurrentUsers();
                    case "13" -> handleViewLogs();
                    case "14" -> handleTriggerFailureMode();
                    case "15" -> handleSwitchUser();
                    case "16" -> handleAdvanceOrderStatus();
                    case "0"  -> { running = false; }
                    default   -> System.out.println("  ✗ Invalid choice. Please try again.");
                }
            } catch (CustomException e) {
                ExceptionHandler.handle(e);
            } catch (Exception e) {
                System.out.println("  ✗ Unexpected error: " + e.getMessage());
            }
            if (running && !choice.equals("0")) pauseForInput();
        }
    }

    // ──────────────────────────────────────────────
    //  Menu Handlers
    // ──────────────────────────────────────────────

    private void handleAddProduct() {
        System.out.println("═══ Add Product ═══");
        String id   = prompt("Product ID (or press Enter to auto-generate)").trim();
        if (id.isEmpty()) id = com.ecommerce.utils.IdGenerator.nextProductId();
        String name  = prompt("Product Name");
        double price = parseDouble(prompt("Price (₹)"));
        int stock    = parseInt(prompt("Stock quantity"));
        Product p = productService.addProduct(id, name, price, stock);
        System.out.println("  ✓ Product added: " + p);
    }

    private void handleViewProducts() {
        System.out.println("═══ All Products ═══");
        productService.printAll();
        System.out.println();
        Collection<Product> low = inventoryService.getLowStockProducts();
        if (!low.isEmpty()) {
            System.out.println("  ⚠ LOW STOCK ALERT:");
            low.forEach(p -> System.out.println("    " + p));
        }
    }

    private void handleAddToCart() {
        System.out.println("═══ Add to Cart [User: " + currentUser + "] ═══");
        String pid = prompt("Product ID");
        int qty    = parseInt(prompt("Quantity"));
        cartService.addToCart(currentUser, pid, qty);
        System.out.println("  ✓ Added to cart.");
        cartService.printCart(currentUser);
    }

    private void handleRemoveFromCart() {
        System.out.println("═══ Remove from Cart [User: " + currentUser + "] ═══");
        cartService.printCart(currentUser);
        String pid = prompt("Product ID to remove");
        cartService.removeFromCart(currentUser, pid);
        System.out.println("  ✓ Item removed.");
    }

    private void handleViewCart() {
        System.out.println("═══ View Cart [User: " + currentUser + "] ═══");
        cartService.printCart(currentUser);
    }

    private void handleApplyCoupon() {
        System.out.println("═══ Apply Coupon [User: " + currentUser + "] ═══");
        System.out.println("  Available coupons: SAVE10 (10% off) | FLAT200 (₹200 off)");
        String code = prompt("Coupon Code");
        if (!couponService.isValidCoupon(code)) {
            throw new CustomException("INVALID_COUPON", "Unknown coupon code: " + code);
        }
        var cart = cartService.getCart(currentUser);
        cart.setAppliedCoupon(code.toUpperCase());
        double discount = couponService.calculateDiscount(cart, code);
        System.out.printf("  ✓ Coupon '%s' applied. Estimated discount: ₹%.2f%n", code.toUpperCase(), discount);
        logger.log(currentUser + " applied coupon " + code);
    }

    private void handlePlaceOrder() {
        System.out.println("═══ Place Order [User: " + currentUser + "] ═══");
        cartService.printCart(currentUser);
        var cart = cartService.getCart(currentUser);
        if (cart.isEmpty()) { System.out.println("  ✗ Cart is empty."); return; }

        String coupon = cart.getAppliedCoupon();
        if (coupon == null) {
            String c = prompt("Enter coupon code (or press Enter to skip)").trim();
            if (!c.isEmpty()) coupon = c;
        }

        System.out.println("  Processing order...");
        Order order = orderEngine.placeOrder(currentUser, coupon);
        System.out.println();
        System.out.println("  ════ Order Summary ════");
        System.out.print("  " + order);
    }

    private void handleCancelOrder() {
        System.out.println("═══ Cancel Order ═══");
        String orderId = prompt("Order ID to cancel");
        orderService.cancelOrder(orderId);
    }

    private void handleViewOrders() {
        System.out.println("═══ View Orders ═══");
        System.out.println("  Options: [1] All  [2] By Status  [3] By Order ID");
        String sub = prompt("Choice");
        switch (sub.trim()) {
            case "1" -> orderService.printAllOrders();
            case "2" -> {
                System.out.println("  Statuses: CREATED | PENDING_PAYMENT | PAID | SHIPPED | DELIVERED | FAILED | CANCELLED");
                String s = prompt("Status").toUpperCase().trim();
                try {
                    orderService.printOrdersByStatus(OrderStatus.valueOf(s));
                } catch (IllegalArgumentException e) {
                    System.out.println("  ✗ Invalid status: " + s);
                }
            }
            case "3" -> {
                String id = prompt("Order ID");
                orderService.printOrderById(id);
            }
            default -> orderService.printAllOrders();
        }
    }

    private void handleLowStockAlert() {
        System.out.println("═══ Inventory Alert ═══");
        Collection<Product> low = inventoryService.getLowStockProducts();
        Collection<Product> out = inventoryService.getOutOfStockProducts();
        if (low.isEmpty() && out.isEmpty()) {
            System.out.println("  ✓ All products have sufficient stock.");
            return;
        }
        if (!low.isEmpty()) {
            System.out.println("  ⚠ LOW STOCK (≤5 units):");
            low.forEach(p -> System.out.println("    " + p));
        }
        if (!out.isEmpty()) {
            System.out.println("  ✗ OUT OF STOCK:");
            out.forEach(p -> System.out.println("    " + p));
        }
    }

    private void handleReturnProduct() {
        System.out.println("═══ Return Product ═══");
        String orderId   = prompt("Order ID");
        String productId = prompt("Product ID to return");
        int qty          = parseInt(prompt("Quantity to return"));
        orderService.returnProduct(orderId, productId, qty);
    }

    private void handleSimulateConcurrentUsers() {
        System.out.println("═══ Simulate Concurrent Users ═══");
        System.out.println("  This simulates multiple users trying to reserve the same product simultaneously.");
        String productId  = prompt("Product ID");
        int qtyPerUser    = parseInt(prompt("Quantity each user wants"));
        int numUsers      = parseInt(prompt("Number of concurrent users (2-10)"));
        numUsers = Math.max(2, Math.min(10, numUsers));

        String[] users = new String[numUsers];
        for (int i = 0; i < numUsers; i++) users[i] = "SimUser" + (i + 1);

        stockEngine.simulateConcurrentReservation(productId, qtyPerUser, users);
    }

    private void handleViewLogs() {
        System.out.println("═══ Audit Logs ═══");
        logger.printAll();
    }

    private void handleTriggerFailureMode() {
        System.out.println("═══ Failure Injection ═══");
        System.out.println("  Failure mode is currently: " + (failureHandler.isFailureModeOn() ? "ON ⚠" : "OFF ✓"));
        System.out.println("  [1] Toggle failure injection  [2] Toggle payment failure");
        String sub = prompt("Choice").trim();
        if (sub.equals("1")) {
            failureHandler.setFailureMode(!failureHandler.isFailureModeOn());
        } else if (sub.equals("2")) {
            // PaymentService force-failure is handled separately; show hint
            System.out.println("  Note: Payment failure rate is 30% by default (simulated randomly).");
            System.out.println("  To force-fail, use failure injection mode (option 1) which affects order creation.");
        }
    }

    private void handleSwitchUser() {
        System.out.println("═══ Switch User ═══");
        System.out.println("  Available users:");
        userRepo.findAll().forEach(u -> System.out.println("    " + u));
        String uid = prompt("Enter User ID");
        if (userRepo.exists(uid)) {
            currentUser = uid;
            System.out.println("  ✓ Switched to user: " + currentUser);
        } else {
            System.out.println("  ✗ User not found: " + uid);
        }
    }

    private void handleAdvanceOrderStatus() {
        System.out.println("═══ Advance Order Status ═══");
        String orderId = prompt("Order ID");
        orderService.advanceOrderStatus(orderId);
    }

    // ──────────────────────────────────────────────
    //  Utility methods
    // ──────────────────────────────────────────────

    private void printBanner() {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║    🛒  Distributed E-Commerce Order Engine  🛒    ║");
        System.out.println("║                                                   ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
        System.out.println("  Demo data loaded: 6 products | Users: U1(Alice), U2(Bob), U3(Charlie)");
        System.out.println("  Available coupons: SAVE10 | FLAT200");
        System.out.println();
    }

    private void printMenu() {
        System.out.println("\n──────────────────────────────────────────────────");
        System.out.println("  Active User: " + currentUser +
                userRepo.findById(currentUser).map(u -> " (" + u.getName() + ")").orElse(""));
        System.out.println("──────────────────────────────────────────────────");
        System.out.println("  PRODUCT        │  CART              │  ORDERS");
        System.out.println("  1. Add Product │  3. Add to Cart    │  7.  Place Order");
        System.out.println("  2. View Prods  │  4. Remove from Cart│  8.  Cancel Order");
        System.out.println("                 │  5. View Cart      │  9.  View Orders");
        System.out.println("                 │  6. Apply Coupon   │  16. Advance Status");
        System.out.println("──────────────────────────────────────────────────");
        System.out.println("  SYSTEM");
        System.out.println("  10. Low Stock Alert    11. Return Product");
        System.out.println("  12. Simulate Concurrent Users");
        System.out.println("  13. View Audit Logs    14. Trigger Failure Mode");
        System.out.println("  15. Switch User         0. Exit");
        System.out.println("──────────────────────────────────────────────────");
    }

    private String prompt(String label) {
        System.out.print("  » " + label + ": ");
        return scanner.nextLine();
    }

    private void pauseForInput() {
        System.out.print("\n  [Press Enter to continue...]");
        scanner.nextLine();
    }

    private double parseDouble(String s) {
        try { return Double.parseDouble(s.trim()); }
        catch (NumberFormatException e) { throw new CustomException("INVALID_INPUT", "Invalid number: " + s); }
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { throw new CustomException("INVALID_INPUT", "Invalid integer: " + s); }
    }
}
