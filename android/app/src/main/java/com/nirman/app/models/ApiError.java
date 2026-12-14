package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

/** Shape used by the backend's error responses, e.g. {"error": "..."}. */
public class ApiError {
    @SerializedName("error")
    public String error;

    @SerializedName("detail")
    public String detail;
}
