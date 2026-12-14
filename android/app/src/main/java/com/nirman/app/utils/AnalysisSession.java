package com.nirman.app.utils;

import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;

/**
 * Simple in-memory session holder that carries the REAL, user-selected location and the
 * REAL backend request/response between activities (Map -> SelectLand -> PlotDetails ->
 * Analyzing -> Result -> DetailedAnalysis / BuildingRules).
 *
 * This replaces MockDataProvider.getSelectedLocation()/getOverviewCards() etc. as the
 * source of truth for anything location- or analysis-specific, so different locations and
 * different plot inputs actually produce different results end-to-end.
 *
 * A process-wide singleton (rather than Intent extras / Parcelable DTOs) is enough here
 * because NIRMAN is a single-task, single-process flow — the moment the process is killed
 * the whole flow restarts from the map anyway.
 */
public final class AnalysisSession {

    private static volatile double selectedLat = 17.3850;   // default: central Hyderabad
    private static volatile double selectedLng = 78.4867;
    private static volatile String selectedName = "Hyderabad";
    private static volatile boolean hasRealSelection = false;

    private static volatile AnalyzeRequest pendingRequest;
    private static volatile AnalyzeResponse lastResponse;

    private AnalysisSession() { }

    public static void setSelectedLocation(double lat, double lng, String name) {
        selectedLat = lat;
        selectedLng = lng;
        selectedName = (name != null && !name.trim().isEmpty()) ? name : selectedName;
        hasRealSelection = true;
    }

    public static double getLat() { return selectedLat; }

    public static double getLng() { return selectedLng; }

    public static String getName() { return selectedName; }

    /** True once the user has actually tapped/searched a point on the real map. */
    public static boolean hasRealSelection() { return hasRealSelection; }

    public static void setPendingRequest(AnalyzeRequest request) {
        pendingRequest = request;
    }

    public static AnalyzeRequest getPendingRequest() {
        return pendingRequest;
    }

    public static void setLastResponse(AnalyzeResponse response) {
        lastResponse = response;
    }

    public static AnalyzeResponse getLastResponse() {
        return lastResponse;
    }

    public static void clearResult() {
        lastResponse = null;
    }
}
