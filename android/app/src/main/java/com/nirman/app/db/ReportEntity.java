package com.nirman.app.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A locally-saved snapshot of a completed /api/nirman/analyze result, for the Reports tab. */
@Entity(tableName = "reports")
public class ReportEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public double latitude;
    public double longitude;
    public String address;

    public String siteStatus;
    public int overallScore;

    /** The full AnalyzeResponse, serialized as JSON via Gson, so the report can be reopened as-is. */
    @NonNull
    public String responseJson = "";

    /** The plot details entered by the user for this analysis, serialized as JSON via Gson. */
    public String plotDetailsJson;

    public long createdAtMillis;
}
