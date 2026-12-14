package com.nirman.app.models;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

public class LandUseDto {
    /**
     * The backend returns the raw properties JSON as-is here (it doesn't know the
     * real zoning field name inside your source data), so this is deserialized as a
     * generic JsonElement rather than a String - it may be a JSON object, or the
     * literal string "Not found for this point" / "Not available".
     */
    @SerializedName("classification")
    public JsonElement classification;

    @SerializedName("source")
    public String source;

    @SerializedName("note")
    public String note;

    public String classificationAsText() {
        if (classification == null || classification.isJsonNull()) return null;
        if (classification.isJsonPrimitive()) return classification.getAsString();
        return classification.toString();
    }
}
