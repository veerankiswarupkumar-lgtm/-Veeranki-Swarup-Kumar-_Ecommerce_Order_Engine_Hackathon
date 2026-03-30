package com.ecommerce.engine;

import com.ecommerce.enums.OrderStatus;
import com.ecommerce.events.EventQueue;
import com.ecommerce.exception.CustomException;
import com.ecommerce.model.Cart;
import com.ecommerce.model.CartItem;
import com.ecommerce.model.Order;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.service.*;
import com.ecommerce.utils.IdGenerator;

import java.util.ArrayList;
import java.util.List;

public class OrderPlacementEngine {
    private final CartRepository cartRepo;
    private final OrderRepository orderRepo;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final CouponService couponService;
    private final StateMachineEngine stateMachine;
    private final TransactionManager txManager;
    private final EventQueue eventQueue;
    private final LoggingService logger;
    private final FraudService fraudService;

    // Idempotency: track in-progress placements per user
    private final java.util.Set<String> inProgressOrders = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    public OrderPlacementEngine(CartRepository cartRepo, OrderRepository orderRepo,
                                InventoryService inventoryService, PaymentService paymentService,
                                CouponService couponService, StateMachineEngine stateMachine,
                                TransactionManager txManager, EventQueue eventQueue,
                                LoggingService logger, FraudService fraudService) {
        this.cartRepo = cartRepo;
        this.orderRepo = orderRepo;
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.couponService = couponService;
        this.stateMachine = stateMachine;
        this.txManager = txManager;
        this.eventQueue = eventQueue;
        this.logger = logger;
        this.fraudService = fraudService;
    }

    public Order placeOrder(String userId, String couponCode) {
        // --- Idempotency: prevent duplicate concurrent placements ---
        String idempotencyKey = userId + ":place_order";
        if (inProgressOrders.contains(idempotencyKey)) {
            throw new CustomException("DUPLICATE_ORDER", "Order already being processed for user: " + userId);
        }

        // Check if idempotency key was recently committed
        if (orderRepo.existsByIdempotencyKey(idempotencyKey)) {
            Order existing = orderRepo.findByIdempotencyKey(idempotencyKey).get();
            System.out.println("  ℹ Duplicate order request detected. Returning existing order: " + existing.getOrderId());
            return existing;
        }

        inProgressOrders.add(idempotencyKey);
        TransactionManager.Transaction tx = txManager.begin("PlaceOrder:" + userId);

        try {
            // Step 1: Validate cart
            Cart cart = cartRepo.getOrCreate(userId);
            if (cart.isEmpty()) throw new CustomException("EMPTY_CART", "Cannot place order with empty cart.");

            List<CartItem> items = new ArrayList<>(cart.getItems().values());
            double originalTotal = cart.getTotal();

            // Step 2: Calculate discount
            double discount = 0;
            if (couponCode != null && !couponCode.isBlank()) {
                discount = couponService.calculateDiscount(cart, couponCode);
                cart.setAppliedCoupon(couponCode);
            } else {
                discount = couponService.calculateDiscount(cart, null);
            }
            String appliedCoupon = cart.getAppliedCoupon();
            double finalTotal = originalTotal - discount;

            System.out.printf("  Cart total: ₹%.2f | Discount: ₹%.2f | Final: ₹%.2f%n", originalTotal, discount, finalTotal);

            // Fraud check
            if (fraudService.isSuspicious(userId, finalTotal)) {
                logger.log("FRAUD DETECTED: User=" + userId + " order blocked");
                throw new CustomException("FRAUD_DETECTED", "Order blocked due to suspicious activity for user: " + userId);
            }

            // Step 3: Lock/deduct stock
            for (CartItem item : items) {
                boolean deducted = inventoryService.deductStock(item.getProductId(), item.getQuantity());
                if (!deducted) throw new CustomException("STOCK_ERROR", "Failed to deduct stock for: " + item.getProductId());
                final String pid = item.getProductId();
                final int qty = item.getQuantity();
                tx.addRollback(() -> inventoryService.restoreStock(pid, qty));
            }

            // Step 4: Create order
            String orderId = IdGenerator.nextOrderId();
            Order order = new Order(orderId, userId, items, originalTotal, discount, appliedCoupon, idempotencyKey);
            stateMachine.transition(order, OrderStatus.PENDING_PAYMENT);
            orderRepo.save(order);
            tx.addRollback(() -> {
                order.setStatus(OrderStatus.FAILED);
                logger.log("TX ROLLBACK: Order " + orderId + " marked FAILED");
            });
            logger.log("ORDER CREATED: " + orderId + " user=" + userId + " total=₹" + finalTotal);

            // Step 5: Process payment
            boolean paid = paymentService.processPayment(orderId, finalTotal);
            if (!paid) {
                tx.rollback();
                stateMachine.transition(order, OrderStatus.FAILED);
                orderRepo.save(order);
                logger.log("ORDER FAILED after payment failure: " + orderId);
                eventQueue.push("PAYMENT_FAILED:" + orderId);
                throw new CustomException("PAYMENT_FAILED", "Payment failed for order: " + orderId);
            }

            // Step 6: Mark paid, clear cart
            stateMachine.transition(order, OrderStatus.PAID);
            orderRepo.save(order);
            cart.clear();
            cartRepo.clear(userId);

            tx.commit();
            inProgressOrders.remove(idempotencyKey);

            // Publish events
            eventQueue.push("ORDER_CREATED:" + orderId);
            eventQueue.push("PAYMENT_SUCCESS:" + orderId);
            eventQueue.push("INVENTORY_UPDATED:" + orderId);

            logger.log("ORDER COMPLETED: " + orderId + " status=PAID");
            System.out.println("  ✓ Order placed successfully! Order ID: " + orderId);
            return order;

        } catch (CustomException e) {
            if (!tx.isCommitted()) tx.rollback();
            inProgressOrders.remove(idempotencyKey);
            throw e;
        } catch (Exception e) {
            if (!tx.isCommitted()) tx.rollback();
            inProgressOrders.remove(idempotencyKey);
            throw new CustomException("ORDER_ERROR", "Unexpected error: " + e.getMessage());
        }
    }
}
