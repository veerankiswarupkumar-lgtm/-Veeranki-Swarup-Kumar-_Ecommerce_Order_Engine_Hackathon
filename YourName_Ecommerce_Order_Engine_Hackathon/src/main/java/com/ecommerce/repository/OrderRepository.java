package com.ecommerce.repository;

import com.ecommerce.enums.OrderStatus;
import com.ecommerce.model.Order;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class OrderRepository {
    private final Map<String, Order> orders = new ConcurrentHashMap<>();
    private final Map<String, String> idempotencyIndex = new ConcurrentHashMap<>();

    public void save(Order order) {
        orders.put(order.getOrderId(), order);
        if (order.getIdempotencyKey() != null) {
            idempotencyIndex.put(order.getIdempotencyKey(), order.getOrderId());
        }
    }

    public Optional<Order> findById(String orderId) {
        return Optional.ofNullable(orders.get(orderId));
    }

    public Collection<Order> findAll() {
        return orders.values();
    }

    public List<Order> findByUser(String userId) {
        return orders.values().stream()
                .filter(o -> o.getUserId().equals(userId))
                .collect(Collectors.toList());
    }

    public List<Order> findByStatus(OrderStatus status) {
        return orders.values().stream()
                .filter(o -> o.getStatus() == status)
                .collect(Collectors.toList());
    }

    public boolean existsByIdempotencyKey(String key) {
        return idempotencyIndex.containsKey(key);
    }

    public Optional<Order> findByIdempotencyKey(String key) {
        String orderId = idempotencyIndex.get(key);
        return orderId != null ? Optional.ofNullable(orders.get(orderId)) : Optional.empty();
    }

    public List<Order> findByUserSince(String userId, long sinceMs) {
        long cutoff = System.currentTimeMillis() - sinceMs;
        return orders.values().stream()
                .filter(o -> o.getUserId().equals(userId))
                .filter(o -> o.getCreatedAt().toEpochSecond(java.time.ZoneOffset.UTC) * 1000 >= cutoff)
                .collect(Collectors.toList());
    }
}
