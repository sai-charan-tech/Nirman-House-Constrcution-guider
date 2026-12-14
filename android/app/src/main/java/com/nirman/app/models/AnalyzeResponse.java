package com.nirman.app.models;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Mirrors exactly what NirmanAnalysisService.analyze() puts into its response map. */
public class AnalyzeResponse {

    @SerializedName("location")
    public LocationDto location;

    @SerializedName("waterRisk")
    public RiskDetail waterRisk;

    @SerializedName("drainageRisk")
    public RiskDetail drainageRisk;

    @SerializedName("restrictions")
    public List<RestrictionDto> restrictions = new ArrayList<>();

    @SerializedName("floodRisk")
    public RiskDetail floodRisk;

    @SerializedName("naturalHazards")
    public NaturalHazardsDto naturalHazards;

    @SerializedName("terrain")
    public TerrainDto terrain;

    @SerializedName("landUse")
    public LandUseDto landUse;

    @SerializedName("buildingRules")
    public BuildingRulesDto buildingRules;

    /** RED / YELLOW / GREEN */
    @SerializedName("siteStatus")
    public String siteStatus;

    @SerializedName("overallScore")
    public int overallScore;

    @SerializedName("reasons")
    public List<String> reasons = new ArrayList<>();

    @SerializedName("warnings")
    public List<String> warnings = new ArrayList<>();

    @SerializedName("recommendations")
    public List<String> recommendations = new ArrayList<>();

    @SerializedName("disclaimer")
    public String disclaimer;
}
