package com.ecommerce.utils;

public class Validator {
    public static boolean isValidProductId(String id) {
        return id != null && !id.isBlank();
    }

    public static boolean isPositiveQty(int qty) {
        return qty > 0;
    }

    public static boolean isValidPrice(double price) {
        return price >= 0;
    }

    public static boolean isValidStock(int stock) {
        return stock >= 0;
    }
}
