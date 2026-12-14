package com.nirman.app.utils;

public final class ValidationUtils {
    private ValidationUtils() { }

    public static boolean isPositiveNumber(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        try {
            double v = Double.parseDouble(text.trim());
            return v > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isPositiveInteger(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        try {
            int v = Integer.parseInt(text.trim());
            return v > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static double toDoubleOrZero(String text) {
        try {
            return Double.parseDouble(text.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
