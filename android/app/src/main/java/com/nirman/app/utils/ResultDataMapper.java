package com.nirman.app.utils;

import com.nirman.app.R;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.models.BuildingRulesDto;
import com.nirman.app.models.KeyValueItem;
import com.nirman.app.models.RestrictionDto;
import com.nirman.app.models.RiskCardItem;
import com.nirman.app.models.RiskDetail;
import com.nirman.app.models.RiskStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns the real /api/nirman/analyze JSON (AnalyzeResponse) into the same UI-model shapes
 * (RiskStatus, RiskCardItem, KeyValueItem) that Result/DetailedAnalysis/BuildingRules
 * screens already know how to render — so those screens now show data that genuinely
 * changes with the selected location and plot inputs, instead of MockDataProvider's fixed
 * Gachibowli sample. MockDataProvider stays as the fallback for the (should-never-happen)
 * case where a screen is opened without a real AnalyzeResponse in AnalysisSession.
 */
public final class ResultDataMapper {
    private ResultDataMapper() { }

    public static RiskStatus overallStatus(AnalyzeResponse response) {
        if (response == null || response.siteStatus == null) return RiskStatus.VERIFICATION_REQUIRED;
        switch (response.siteStatus.toUpperCase(Locale.US)) {
            case "RED": return RiskStatus.HIGH_RISK;
            case "GREEN": return RiskStatus.SAFE;
            case "YELLOW":
            default: return RiskStatus.CAUTION;
        }
    }

    private static RiskStatus statusFromLevel(String level) {
        if (level == null) return RiskStatus.VERIFICATION_REQUIRED;
        switch (level.toUpperCase(Locale.US)) {
            case "HIGH": return RiskStatus.HIGH_RISK;
            case "MODERATE": return RiskStatus.CAUTION;
            case "LOW": return RiskStatus.SAFE;
            case "UNKNOWN":
            case "NOT AVAILABLE":
            default: return RiskStatus.VERIFICATION_REQUIRED;
        }
    }

    private static String levelLabel(String level) {
        if (level == null) return "Not available";
        switch (level.toUpperCase(Locale.US)) {
            case "HIGH": return "High";
            case "MODERATE": return "Moderate";
            case "LOW": return "Low";
            case "NOT AVAILABLE": return "Not available";
            default: return "Verification required";
        }
    }

    public static List<RiskCardItem> overviewCards(AnalyzeResponse response) {
        List<RiskCardItem> list = new ArrayList<>();
        if (response == null) return list;

        if (response.waterRisk != null) {
            list.add(new RiskCardItem(R.drawable.ic_water, "Water-body risk",
                    levelLabel(response.waterRisk.level), statusFromLevel(response.waterRisk.level)));
        }
        if (response.floodRisk != null) {
            list.add(new RiskCardItem(R.drawable.ic_flood, "Flood risk",
                    levelLabel(response.floodRisk.level), statusFromLevel(response.floodRisk.level)));
        }
        if (response.drainageRisk != null) {
            list.add(new RiskCardItem(R.drawable.ic_drain, "Drainage risk",
                    levelLabel(response.drainageRisk.level), statusFromLevel(response.drainageRisk.level)));
        }

        int restrictionCount = response.restrictions != null ? response.restrictions.size() : 0;
        list.add(new RiskCardItem(R.drawable.ic_ftl, "FTL / Buffer",
                restrictionCount > 0 ? restrictionCount + " item(s) to verify" : "No flagged items",
                RiskStatus.VERIFICATION_REQUIRED));

        String landUseText = response.landUse != null ? response.landUse.classificationAsText() : null;
        boolean landUseKnown = landUseText != null && !landUseText.toLowerCase(Locale.US).contains("not available")
                && !landUseText.toLowerCase(Locale.US).contains("not found");
        list.add(new RiskCardItem(R.drawable.ic_landuse, "Land use / Zoning",
                landUseKnown ? landUseText : "Verification required",
                landUseKnown ? RiskStatus.SAFE : RiskStatus.VERIFICATION_REQUIRED));

        boolean buildingRulesKnown = response.buildingRules != null
                && response.buildingRules.source != null;
        list.add(new RiskCardItem(R.drawable.ic_document, "Building rules",
                buildingRulesKnown ? "Matched from regulations data" : "Verification Required",
                buildingRulesKnown ? RiskStatus.SAFE : RiskStatus.VERIFICATION_REQUIRED));

        return list;
    }

    public static List<KeyValueItem> environmentalDetails(AnalyzeResponse response) {
        List<KeyValueItem> list = new ArrayList<>();
        if (response == null) return list;

        RiskDetail water = response.waterRisk;
        if (water != null) {
            String feature = water.getNearestFeature();
            Double dist = water.getDistance();
            String value = (feature != null && dist != null)
                    ? String.format(Locale.US, "%.0f m · %s", dist, feature)
                    : levelLabel(water.level);
            list.add(new KeyValueItem("Nearby Water Bodies", value, R.drawable.ic_water));
        }
        if (response.floodRisk != null) {
            list.add(new KeyValueItem("Flood Risk", levelLabel(response.floodRisk.level), R.drawable.ic_flood));
        }
        if (response.drainageRisk != null) {
            list.add(new KeyValueItem("Drainage / Nala", levelLabel(response.drainageRisk.level), R.drawable.ic_drain));
        }
        int restrictionCount = response.restrictions != null ? response.restrictions.size() : 0;
        list.add(new KeyValueItem("FTL / Buffer",
                restrictionCount > 0 ? "Verification Required (" + restrictionCount + ")" : "None flagged",
                R.drawable.ic_ftl));
        if (response.terrain != null) {
            String terrainValue = (response.terrain.elevation != null ? response.terrain.elevation : "Not available")
                    + (response.terrain.slope != null ? (" · slope " + response.terrain.slope) : "");
            list.add(new KeyValueItem("Terrain / Elevation", terrainValue, R.drawable.ic_elevation));
        }
        return list;
    }

    public static List<KeyValueItem> landUseZoning(AnalyzeResponse response) {
        List<KeyValueItem> list = new ArrayList<>();
        if (response == null || response.landUse == null) return list;
        String classification = response.landUse.classificationAsText();
        list.add(new KeyValueItem("Classification", classification != null ? classification : "Not available"));
        if (response.landUse.note != null) {
            list.add(new KeyValueItem("Note", response.landUse.note));
        }
        return list;
    }

    public static List<KeyValueItem> restrictionsList(AnalyzeResponse response) {
        List<KeyValueItem> list = new ArrayList<>();
        if (response == null || response.restrictions == null) return list;
        for (RestrictionDto r : response.restrictions) {
            list.add(new KeyValueItem(r.type != null ? r.type : "Restriction",
                    r.reason != null ? r.reason : "Verification required"));
        }
        return list;
    }

    public static List<KeyValueItem> setbacksMargins(AnalyzeResponse response) {
        List<KeyValueItem> list = new ArrayList<>();
        BuildingRulesDto br = response != null ? response.buildingRules : null;
        if (br == null) return list;
        list.add(new KeyValueItem("Setback", nullSafe(br.setback)));
        if (br.source != null) {
            list.add(new KeyValueItem("Source", br.source));
        }
        return list;
    }

    public static List<KeyValueItem> farFsi(AnalyzeResponse response) {
        List<KeyValueItem> list = new ArrayList<>();
        BuildingRulesDto br = response != null ? response.buildingRules : null;
        if (br == null) return list;
        list.add(new KeyValueItem("Permissible FAR / FSI", nullSafe(br.farFsi)));
        list.add(new KeyValueItem("Floor Limit", nullSafe(br.floorLimit)));
        return list;
    }

    public static List<KeyValueItem> heightLimits(AnalyzeResponse response) {
        List<KeyValueItem> list = new ArrayList<>();
        BuildingRulesDto br = response != null ? response.buildingRules : null;
        if (br == null) return list;
        list.add(new KeyValueItem("Permissible Height", nullSafe(br.maximumHeight)));
        return list;
    }

    private static String nullSafe(String s) {
        return (s == null || s.trim().isEmpty()) ? "Cannot determine from available data." : s;
    }
}
