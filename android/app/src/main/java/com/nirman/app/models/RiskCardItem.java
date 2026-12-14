package com.nirman.app.models;

import com.nirman.app.utils.RiskLevel;

/** UI-only wrapper for one row on the Result screen's risk-card list. Built entirely from AnalyzeResponse. */
public class RiskCardItem {
    public final String title;
    public final int iconRes;
    public final RiskLevel level;
    public final String statusLabel;

    // Detail-dialog fields - each may be null/"Not specified" if the backend didn't provide it.
    public final String whatChecked;
    public final String resultText;
    public final String distanceOrValue;
    public final String source;
    public final String whyFlagged;
    public final String whatToVerify;

    public RiskCardItem(String title, int iconRes, RiskLevel level, String statusLabel,
                         String whatChecked, String resultText, String distanceOrValue,
                         String source, String whyFlagged, String whatToVerify) {
        this.title = title;
        this.iconRes = iconRes;
        this.level = level;
        this.statusLabel = statusLabel;
        this.whatChecked = whatChecked;
        this.resultText = resultText;
        this.distanceOrValue = distanceOrValue;
        this.source = source;
        this.whyFlagged = whyFlagged;
        this.whatToVerify = whatToVerify;
    }
}
