package com.ecommerce.service;

import com.ecommerce.exception.CustomException;
import com.ecommerce.model.Cart;
import com.ecommerce.model.CartItem;
import com.ecommerce.model.Coupon;
import com.ecommerce.utils.Constants;

import java.util.HashMap;
import java.util.Map;

public class CouponService {
    private final Map<String, Coupon> coupons = new HashMap<>();

    public CouponService() {
        coupons.put("SAVE10", new Coupon("SAVE10", 10, 0));
        coupons.put("FLAT200", new Coupon("FLAT200", 0, 200));
    }

    public double calculateDiscount(Cart cart, String couponCode) {
        double total = cart.getTotal();
        double discount = 0;

        // Rule 1: Total > 1000 → 10% discount
        if (total > Constants.BULK_DISCOUNT_THRESHOLD) {
            discount += total * (Constants.BULK_DISCOUNT_PERCENT / 100.0);
        }

        // Rule 2: Any product qty > 3 → extra 5%
        for (CartItem item : cart.getItems().values()) {
            if (item.getQuantity() > Constants.BULK_QTY_THRESHOLD) {
                discount += item.getSubtotal() * (Constants.BULK_QTY_EXTRA_PERCENT / 100.0);
            }
        }

        // Rule 3: Coupon code
        if (couponCode != null && !couponCode.isBlank()) {
            Coupon coupon = coupons.get(couponCode.toUpperCase());
            if (coupon == null) throw new CustomException("INVALID_COUPON", "Unknown coupon: " + couponCode);
            discount += coupon.apply(total - discount);
        }

        // Ensure discount doesn't exceed total
        return Math.min(discount, total);
    }

    public Coupon getCoupon(String code) {
        return coupons.get(code.toUpperCase());
    }

    public boolean isValidCoupon(String code) {
        return coupons.containsKey(code.toUpperCase());
    }
}
