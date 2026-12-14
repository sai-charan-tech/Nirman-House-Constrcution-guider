package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

/**
 * Mirrors com.nirman.App.AnalyzeRequest exactly. The backend only accepts these six
 * fields for /api/nirman/analyze - it has no fields for floors, construction type,
 * purpose, basement, or existing structure. Those are collected in the Plot Details
 * screen for the user's own record-keeping and are shown on the Result screen, but
 * they are NOT sent to the backend because it does not read them.
 */
public class AnalyzeRequest {

    @SerializedName("latitude")
    private final Double latitude;

    @SerializedName("longitude")
    private final Double longitude;

    @SerializedName("plotArea")
    private final Double plotArea;

    @SerializedName("roadWidth")
    private final Double roadWidth;

    @SerializedName("plotUnit")
    private final String plotUnit;

    @SerializedName("buildingType")
    private final String buildingType;

    public AnalyzeRequest(Double latitude, Double longitude, Double plotArea,
                           Double roadWidth, String plotUnit, String buildingType) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.plotArea = plotArea;
        this.roadWidth = roadWidth;
        this.plotUnit = plotUnit;
        this.buildingType = buildingType;
    }

    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Double getPlotArea() { return plotArea; }
    public Double getRoadWidth() { return roadWidth; }
    public String getPlotUnit() { return plotUnit; }
    public String getBuildingType() { return buildingType; }
}
