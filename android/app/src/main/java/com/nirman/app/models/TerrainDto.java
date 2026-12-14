package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

public class TerrainDto {
    @SerializedName("elevation")
    public String elevation;

    @SerializedName("slope")
    public String slope;

    @SerializedName("terrainRisk")
    public String terrainRisk;

    @SerializedName("note")
    public String note;
}
