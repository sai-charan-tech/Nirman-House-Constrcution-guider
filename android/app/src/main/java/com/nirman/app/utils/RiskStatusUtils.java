package com.nirman.app.utils;

import android.content.Context;
import androidx.core.content.ContextCompat;
import com.nirman.app.R;
import com.nirman.app.models.RiskStatus;

/** Central place mapping a RiskStatus to its label + color, so it's never scattered. */
public class RiskStatusUtils {

    public static String label(RiskStatus status) {
        switch (status) {
            case SAFE: return "SAFE";
            case CAUTION: return "CAUTION";
            case HIGH_RISK: return "HIGH RISK";
            case VERIFICATION_REQUIRED:
            default: return "VERIFICATION REQUIRED";
        }
    }

    public static int colorRes(RiskStatus status) {
        switch (status) {
            case SAFE: return R.color.status_safe;
            case CAUTION: return R.color.status_caution;
            case HIGH_RISK: return R.color.status_high_risk;
            case VERIFICATION_REQUIRED:
            default: return R.color.status_verification;
        }
    }

    public static int color(Context context, RiskStatus status) {
        return ContextCompat.getColor(context, colorRes(status));
    }

    public static String description(RiskStatus overall) {
        switch (overall) {
            case SAFE:
                return "No major risks found for this location based on available data.";
            case CAUTION:
                return "Some risks or restrictions need to be checked before construction.";
            case HIGH_RISK:
                return "Significant risks detected. Construction here needs careful review.";
            case VERIFICATION_REQUIRED:
            default:
                return "Some information could not be confirmed. Manual verification is recommended.";
        }
    }
}