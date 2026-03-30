package com.ecommerce.utils;

import java.util.concurrent.atomic.AtomicInteger;

public class IdGenerator {
    private static final AtomicInteger orderCounter = new AtomicInteger(1000);
    private static final AtomicInteger productCounter = new AtomicInteger(100);

    public static String nextOrderId() {
        return "ORD-" + orderCounter.incrementAndGet();
    }

    public static String nextProductId() {
        return "PRD-" + productCounter.incrementAndGet();
    }
}
