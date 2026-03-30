package com.ecommerce.service;

import com.ecommerce.engine.StateMachineEngine;
import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.CustomException;
import com.ecommerce.model.CartItem;
import com.ecommerce.model.Order;
import com.ecommerce.repository.OrderRepository;

import java.util.Collection;
import java.util.List;

public class OrderService {
    private final OrderRepository orderRepo;
    private final InventoryService inventoryService;
    private final StateMachineEngine stateMachine;
    private final LoggingService logger;

    public OrderService(OrderRepository orderRepo, InventoryService inventoryService,
                        StateMachineEngine stateMachine, LoggingService logger) {
        this.orderRepo = orderRepo;
        this.inventoryService = inventoryService;
        this.stateMachine = stateMachine;
        this.logger = logger;
    }

    public Order getOrder(String orderId) {
        return orderRepo.findById(orderId)
                .orElseThrow(() -> new CustomException("NOT_FOUND", "Order not found: " + orderId));
    }

    public void printAllOrders() {
        Collection<Order> all = orderRepo.findAll();
        if (all.isEmpty()) { System.out.println("  No orders found."); return; }
        all.forEach(o -> {
            System.out.println("  ----------------------------");
            System.out.print("  " + o);
        });
    }

    public void printOrdersByStatus(OrderStatus status) {
        List<Order> orders = orderRepo.findByStatus(status);
        if (orders.isEmpty()) { System.out.println("  No orders with status: " + status); return; }
        orders.forEach(o -> {
            System.out.println("  ----------------------------");
            System.out.print("  " + o);
        });
    }

    public void printOrderById(String orderId) {
        Order o = getOrder(orderId);
        System.out.println("  ----------------------------");
        System.out.print("  " + o);
    }

    public void cancelOrder(String orderId) {
        Order order = getOrder(orderId);
        if (order.getStatus() == OrderStatus.CANCELLED)
            throw new CustomException("ALREADY_CANCELLED", "Order already cancelled: " + orderId);
        if (order.getStatus() == OrderStatus.DELIVERED)
            throw new CustomException("CANNOT_CANCEL", "Cannot cancel a delivered order.");

        stateMachine.transition(order, OrderStatus.CANCELLED);

        // Restore stock
        for (CartItem item : order.getItems()) {
            inventoryService.restoreStock(item.getProductId(), item.getQuantity());
        }
        logger.log("Order CANCELLED: " + orderId + " stock restored");
        System.out.println("  ✓ Order " + orderId + " cancelled and stock restored.");
    }

    public void returnProduct(String orderId, String productId, int returnQty) {
        Order order = getOrder(orderId);
        if (order.getStatus() != OrderStatus.DELIVERED)
            throw new CustomException("CANNOT_RETURN", "Can only return delivered orders.");

        CartItem item = order.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new CustomException("NOT_IN_ORDER", "Product not in order: " + productId));

        if (returnQty <= 0 || returnQty > item.getQuantity())
            throw new CustomException("INVALID_QTY", "Return qty must be between 1 and " + item.getQuantity());

        // Restore stock
        inventoryService.restoreStock(productId, returnQty);

        // Update order total (partial refund)
        double refundAmount = item.getPrice() * returnQty;
        order.setFinalTotal(order.getFinalTotal() - refundAmount);

        logger.log("RETURN: Order=" + orderId + " product=" + productId + " qty=" + returnQty + " refund=₹" + refundAmount);
        System.out.printf("  ✓ Returned %d unit(s) of %s. Refund: ₹%.2f. New order total: ₹%.2f%n",
                returnQty, productId, refundAmount, order.getFinalTotal());
    }

    public void advanceOrderStatus(String orderId) {
        Order order = getOrder(orderId);
        OrderStatus current = order.getStatus();
        OrderStatus next = switch (current) {
            case CREATED -> OrderStatus.PENDING_PAYMENT;
            case PENDING_PAYMENT -> OrderStatus.PAID;
            case PAID -> OrderStatus.SHIPPED;
            case SHIPPED -> OrderStatus.DELIVERED;
            default -> throw new CustomException("NO_TRANSITION", "Cannot advance from status: " + current);
        };
        stateMachine.transition(order, next);
        logger.log("Order " + orderId + " advanced to " + next);
        System.out.println("  ✓ Order " + orderId + " status: " + current + " → " + next);
    }
}
