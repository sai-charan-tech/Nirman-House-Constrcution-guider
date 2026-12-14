package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

public class BuildingRulesDto {
    @SerializedName("setback")
    public String setback;

    @SerializedName("farFsi")
    public String farFsi;

    @SerializedName("maximumHeight")
    public String maximumHeight;

    @SerializedName("floorLimit")
    public String floorLimit;

    @SerializedName("source")
    public String source;
}
