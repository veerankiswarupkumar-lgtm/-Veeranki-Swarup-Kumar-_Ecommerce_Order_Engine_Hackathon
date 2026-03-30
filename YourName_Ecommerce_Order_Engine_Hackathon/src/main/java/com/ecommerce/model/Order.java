package com.ecommerce.model;

import com.ecommerce.enums.OrderStatus;
import java.time.LocalDateTime;
import java.util.*;

public class Order {
    private String orderId;
    private String userId;
    private List<CartItem> items;
    private double originalTotal;
    private double discountAmount;
    private double finalTotal;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private String couponApplied;
    private String idempotencyKey;

    public Order(String orderId, String userId, List<CartItem> items,
                 double originalTotal, double discountAmount, String couponApplied, String idempotencyKey) {
        this.orderId = orderId;
        this.userId = userId;
        this.items = new ArrayList<>(items);
        this.originalTotal = originalTotal;
        this.discountAmount = discountAmount;
        this.finalTotal = originalTotal - discountAmount;
        this.status = OrderStatus.CREATED;
        this.createdAt = LocalDateTime.now();
        this.couponApplied = couponApplied;
        this.idempotencyKey = idempotencyKey;
    }

    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public List<CartItem> getItems() { return items; }
    public double getOriginalTotal() { return originalTotal; }
    public double getDiscountAmount() { return discountAmount; }
    public double getFinalTotal() { return finalTotal; }
    public void setFinalTotal(double t) { this.finalTotal = t; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCouponApplied() { return couponApplied; }
    public String getIdempotencyKey() { return idempotencyKey; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Order ID : %s\n", orderId));
        sb.append(String.format("User     : %s\n", userId));
        sb.append(String.format("Status   : %s\n", status));
        sb.append(String.format("Created  : %s\n", createdAt));
        sb.append("Items:\n");
        items.forEach(i -> sb.append("  ").append(i).append("\n"));
        sb.append(String.format("Original : ₹%.2f\n", originalTotal));
        if (discountAmount > 0)
            sb.append(String.format("Discount : -₹%.2f\n", discountAmount));
        if (couponApplied != null)
            sb.append(String.format("Coupon   : %s\n", couponApplied));
        sb.append(String.format("Total    : ₹%.2f\n", finalTotal));
        return sb.toString();
    }
}
