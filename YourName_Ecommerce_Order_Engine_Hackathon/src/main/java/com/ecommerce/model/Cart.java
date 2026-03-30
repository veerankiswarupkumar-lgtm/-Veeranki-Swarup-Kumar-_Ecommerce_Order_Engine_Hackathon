package com.ecommerce.model;

import java.util.*;

public class Cart {
    private String userId;
    private Map<String, CartItem> items;
    private String appliedCoupon;

    public Cart(String userId) {
        this.userId = userId;
        this.items = new LinkedHashMap<>();
    }

    public String getUserId() { return userId; }
    public Map<String, CartItem> getItems() { return items; }
    public String getAppliedCoupon() { return appliedCoupon; }
    public void setAppliedCoupon(String coupon) { this.appliedCoupon = coupon; }

    public void addItem(CartItem item) {
        if (items.containsKey(item.getProductId())) {
            CartItem existing = items.get(item.getProductId());
            existing.setQuantity(existing.getQuantity() + item.getQuantity());
        } else {
            items.put(item.getProductId(), item);
        }
    }

    public boolean removeItem(String productId) {
        return items.remove(productId) != null;
    }

    public boolean updateQuantity(String productId, int qty) {
        if (items.containsKey(productId)) {
            if (qty <= 0) {
                items.remove(productId);
            } else {
                items.get(productId).setQuantity(qty);
            }
            return true;
        }
        return false;
    }

    public double getTotal() {
        return items.values().stream().mapToDouble(CartItem::getSubtotal).sum();
    }

    public boolean isEmpty() { return items.isEmpty(); }

    public void clear() {
        items.clear();
        appliedCoupon = null;
    }

    @Override
    public String toString() {
        if (items.isEmpty()) return "  Cart is empty.";
        StringBuilder sb = new StringBuilder();
        items.values().forEach(i -> sb.append(i).append("\n"));
        sb.append(String.format("  Subtotal: ₹%.2f", getTotal()));
        if (appliedCoupon != null) sb.append(" | Coupon: ").append(appliedCoupon);
        return sb.toString();
    }
}
