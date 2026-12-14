package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

public class LocationDto {
    @SerializedName("latitude")
    public Double latitude;

    @SerializedName("longitude")
    public Double longitude;
}
