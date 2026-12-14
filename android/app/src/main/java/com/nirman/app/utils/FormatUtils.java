package com.nirman.app.utils;

import java.util.Locale;

public final class FormatUtils {
    private FormatUtils() { }

    public static String coordinate(double lat, double lng) {
        String latDir = lat >= 0 ? "N" : "S";
        String lngDir = lng >= 0 ? "E" : "W";
        return String.format(Locale.US, "%.4f\u00B0 %s, %.4f\u00B0 %s",
                Math.abs(lat), latDir, Math.abs(lng), lngDir);
    }

    public static String distance(Double meters) {
        if (meters == null) return "Unknown";
        if (meters >= 1000) {
            return String.format(Locale.US, "%.2f km", meters / 1000.0);
        }
        return String.format(Locale.US, "%.0f m", meters);
    }

    public static String orDash(String value) {
        return (value == null || value.trim().isEmpty()) ? "\u2014" : value;
    }
}
