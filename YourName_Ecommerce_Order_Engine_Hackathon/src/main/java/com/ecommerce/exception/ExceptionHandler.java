package com.ecommerce.exception;

public class ExceptionHandler {
    public static void handle(Exception e) {
        if (e instanceof CustomException ce) {
            System.out.println("  ✗ Error [" + ce.getCode() + "]: " + ce.getMessage());
        } else {
            System.out.println("  ✗ Unexpected error: " + e.getMessage());
        }
    }
}
