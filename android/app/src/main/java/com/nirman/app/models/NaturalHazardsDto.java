package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

public class NaturalHazardsDto {
    @SerializedName("flood")
    public String flood;

    @SerializedName("landslide")
    public String landslide;

    @SerializedName("seismic")
    public String seismic;
}
