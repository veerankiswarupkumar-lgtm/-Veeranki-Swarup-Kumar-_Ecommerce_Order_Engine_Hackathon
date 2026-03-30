package com.ecommerce.utils;

public class Constants {
    public static final int LOW_STOCK_THRESHOLD = 5;
    public static final long RESERVATION_EXPIRY_MS = 10 * 60 * 1000L; // 10 minutes
    public static final double BULK_DISCOUNT_THRESHOLD = 1000.0;
    public static final double BULK_DISCOUNT_PERCENT = 10.0;
    public static final int BULK_QTY_THRESHOLD = 3;
    public static final double BULK_QTY_EXTRA_PERCENT = 5.0;
    public static final int FRAUD_ORDER_COUNT = 3;
    public static final long FRAUD_WINDOW_MS = 60 * 1000L; // 1 minute
    public static final double FRAUD_HIGH_VALUE = 10000.0;
    public static final double PAYMENT_FAILURE_RATE = 0.3; // 30% failure rate
}
