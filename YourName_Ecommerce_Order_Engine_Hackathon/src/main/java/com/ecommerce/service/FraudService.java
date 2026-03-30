package com.ecommerce.service;

import com.ecommerce.model.Order;
import com.ecommerce.model.User;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.utils.Constants;

import java.util.List;

public class FraudService {
    private final OrderRepository orderRepo;

    public FraudService(OrderRepository orderRepo) {
        this.orderRepo = orderRepo;
    }

    public boolean isSuspicious(String userId, double orderTotal) {
        // Rule 1: 3+ orders in 1 minute
        List<Order> recentOrders = orderRepo.findByUserSince(userId, Constants.FRAUD_WINDOW_MS);
        if (recentOrders.size() >= Constants.FRAUD_ORDER_COUNT) {
            System.out.println("  ⚠ FRAUD ALERT: User " + userId + " placed " + recentOrders.size() + " orders in 1 minute!");
            return true;
        }

        // Rule 2: High-value order
        if (orderTotal >= Constants.FRAUD_HIGH_VALUE) {
            System.out.println("  ⚠ FRAUD ALERT: High-value order ₹" + String.format("%.2f", orderTotal) + " by user " + userId);
            return true;
        }

        return false;
    }
}
