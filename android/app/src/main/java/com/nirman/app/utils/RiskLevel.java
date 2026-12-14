package com.nirman.app.utils;

import android.content.Context;

import com.nirman.app.R;

/**
 * Maps the free-text level/status strings the backend returns (HIGH, MODERATE, LOW,
 * UNKNOWN, NOT AVAILABLE, RED, YELLOW, GREEN, Clear, Restricted, Verification Required,
 * Compliant, Non-compliant, Applicable, ...) onto one of four visual tiers.
 * This is presentation-only bucketing; it never changes or re-derives the backend's verdict.
 */
public enum RiskLevel {
    GOOD, CAUTION, HIGH, UNKNOWN;

    public static RiskLevel from(String raw) {
        if (raw == null) return UNKNOWN;
        String v = raw.trim().toUpperCase();
        switch (v) {
            case "LOW":
            case "GREEN":
            case "SAFE":
            case "CLEAR":
            case "COMPLIANT":
            case "APPLICABLE":
            case "RESIDENTIAL":
                return GOOD;
            case "MODERATE":
            case "YELLOW":
            case "CAUTION":
            case "VERIFICATION REQUIRED":
            case "NEEDS VERIFICATION":
                return CAUTION;
            case "HIGH":
            case "RED":
            case "RESTRICTED":
            case "NON-COMPLIANT":
                return HIGH;
            default:
                return UNKNOWN;
        }
    }

    public int colorRes() {
        switch (this) {
            case GOOD: return R.color.status_green;
            case CAUTION: return R.color.status_yellow;
            case HIGH: return R.color.status_red;
            default: return R.color.status_grey;
        }
    }

    public int bgColorRes() {
        switch (this) {
            case GOOD: return R.color.status_green_bg;
            case CAUTION: return R.color.status_yellow_bg;
            case HIGH: return R.color.status_red_bg;
            default: return R.color.status_grey_bg;
        }
    }

    public int chipDrawableRes() {
        switch (this) {
            case GOOD: return R.drawable.bg_chip_green;
            case CAUTION: return R.drawable.bg_chip_yellow;
            case HIGH: return R.drawable.bg_chip_red;
            default: return R.drawable.bg_chip_grey;
        }
    }

    public int bannerDrawableRes() {
        switch (this) {
            case GOOD: return R.drawable.bg_banner_green;
            case CAUTION: return R.drawable.bg_banner_yellow;
            case HIGH: return R.drawable.bg_banner_red;
            default: return R.drawable.bg_banner_yellow;
        }
    }

    public String displayLabel(Context context) {
        switch (this) {
            case GOOD: return "SAFE";
            case CAUTION: return "CAUTION";
            case HIGH: return "HIGH RISK";
            default: return "VERIFICATION REQUIRED";
        }
    }
}
