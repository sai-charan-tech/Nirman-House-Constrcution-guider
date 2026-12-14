package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

public class RestrictionDto {
    @SerializedName("type")
    public String type;

    @SerializedName("insideRestrictedArea")
    public Boolean insideRestrictedArea;

    @SerializedName("source")
    public String source;

    @SerializedName("verificationRequired")
    public Boolean verificationRequired;

    @SerializedName("note")
    public String note;

    @SerializedName("status")
    public String status;
}
