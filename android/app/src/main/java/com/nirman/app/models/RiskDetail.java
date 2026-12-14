package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

/**
 * Generic shape used for waterRisk / drainageRisk / floodRisk in the backend response.
 * Not every field is present for every risk type - e.g. drainageRisk uses
 * "nearestDrain"/"nearestDrainMeters" while waterRisk uses "nearestWaterBody"/
 * "distanceMeters". All fields are therefore nullable; the UI only shows what's present.
 */
public class RiskDetail {
    @SerializedName("nearestWaterBody")
    public String nearestWaterBody;

    @SerializedName("nearestDrain")
    public String nearestDrain;

    @SerializedName("distanceMeters")
    public Double distanceMeters;

    @SerializedName("nearestDrainMeters")
    public Double nearestDrainMeters;

    @SerializedName("applicableBufferMeters")
    public Double applicableBufferMeters;

    @SerializedName("source")
    public String source;

    /** HIGH / MODERATE / LOW / UNKNOWN / NOT AVAILABLE */
    @SerializedName("level")
    public String level;

    public Double getDistance() {
        if (distanceMeters != null) return distanceMeters;
        if (nearestDrainMeters != null) return nearestDrainMeters;
        return null;
    }

    public String getNearestFeature() {
        return nearestWaterBody != null ? nearestWaterBody : nearestDrain;
    }
}
