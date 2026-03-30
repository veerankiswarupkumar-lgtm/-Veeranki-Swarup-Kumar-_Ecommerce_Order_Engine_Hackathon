package com.ecommerce.engine;

import com.ecommerce.enums.OrderStatus;
import com.ecommerce.exception.CustomException;
import com.ecommerce.model.Order;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class StateMachineEngine {
    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        VALID_TRANSITIONS.put(OrderStatus.CREATED,          EnumSet.of(OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, OrderStatus.FAILED));
        VALID_TRANSITIONS.put(OrderStatus.PENDING_PAYMENT,  EnumSet.of(OrderStatus.PAID, OrderStatus.FAILED, OrderStatus.CANCELLED));
        VALID_TRANSITIONS.put(OrderStatus.PAID,             EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED));
        VALID_TRANSITIONS.put(OrderStatus.SHIPPED,          EnumSet.of(OrderStatus.DELIVERED));
        VALID_TRANSITIONS.put(OrderStatus.DELIVERED,        EnumSet.noneOf(OrderStatus.class));
        VALID_TRANSITIONS.put(OrderStatus.FAILED,           EnumSet.noneOf(OrderStatus.class));
        VALID_TRANSITIONS.put(OrderStatus.CANCELLED,        EnumSet.noneOf(OrderStatus.class));
    }

    public void transition(Order order, OrderStatus newStatus) {
        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(order.getStatus(), EnumSet.noneOf(OrderStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new CustomException("INVALID_TRANSITION",
                    "Cannot transition order " + order.getOrderId() + " from " + order.getStatus() + " to " + newStatus);
        }
        order.setStatus(newStatus);
    }

    public boolean canTransition(Order order, OrderStatus newStatus) {
        return VALID_TRANSITIONS.getOrDefault(order.getStatus(), EnumSet.noneOf(OrderStatus.class)).contains(newStatus);
    }
}
