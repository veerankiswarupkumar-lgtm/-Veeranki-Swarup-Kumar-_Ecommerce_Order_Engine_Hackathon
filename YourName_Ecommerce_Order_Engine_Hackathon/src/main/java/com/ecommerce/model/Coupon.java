package com.ecommerce.model;

public class Coupon {
    private String code;
    private double percentOff;   // 0 if flat
    private double flatOff;      // 0 if percent

    public Coupon(String code, double percentOff, double flatOff) {
        this.code = code;
        this.percentOff = percentOff;
        this.flatOff = flatOff;
    }

    public String getCode() { return code; }
    public double getPercentOff() { return percentOff; }
    public double getFlatOff() { return flatOff; }

    public double apply(double total) {
        if (percentOff > 0) return total * (percentOff / 100.0);
        return Math.min(flatOff, total);
    }

    @Override
    public String toString() {
        if (percentOff > 0) return code + " → " + percentOff + "% off";
        return code + " → ₹" + flatOff + " off";
    }
}
