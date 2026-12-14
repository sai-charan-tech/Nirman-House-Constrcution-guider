package com.nirman.app.utils;

import com.nirman.app.R;
import com.nirman.app.models.AnalysisStep;
import com.nirman.app.models.DatasetItem;
import com.nirman.app.models.KeyValueItem;
import com.nirman.app.models.LegendItem;
import com.nirman.app.models.LocationInfo;
import com.nirman.app.models.MapLayer;
import com.nirman.app.models.PlotDetails;
import com.nirman.app.models.ReportItem;
import com.nirman.app.models.RiskCardItem;
import com.nirman.app.models.RiskStatus;
import com.nirman.app.models.SavedLocationItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Single centralized source of dummy/sample data for the whole UI-only build.
 * When the Flask/GIS backend is wired up later, each getter here should be
 * swapped for the equivalent Retrofit repository call — nothing else in the
 * UI layer needs to change since screens only ever read from this class.
 */
public class MockDataProvider {

    public static LocationInfo getSelectedLocation() {
        return new LocationInfo("Gachibowli", "Hyderabad", 17.4432, 78.3489, "2,000 sq. yards");
    }

    public static List<String> getRecentSearches() {
        return Arrays.asList("Gachibowli, Hyderabad", "Miyapur, Hyderabad", "Kondapur, Hyderabad");
    }

    public static PlotDetails getDefaultPlotDetails() {
        return new PlotDetails();
    }

    public static List<AnalysisStep> getAnalysisSteps() {
        List<AnalysisStep> steps = new ArrayList<>();
        steps.add(new AnalysisStep("Fetching location details", AnalysisStep.State.DONE));
        steps.add(new AnalysisStep("Checking water bodies & FTL", AnalysisStep.State.DONE));
        steps.add(new AnalysisStep("Analyzing flood risk", AnalysisStep.State.RUNNING));
        steps.add(new AnalysisStep("Checking drainage & nala", AnalysisStep.State.PENDING));
        steps.add(new AnalysisStep("Land use / zoning", AnalysisStep.State.PENDING));
        steps.add(new AnalysisStep("Building rules (FAR/FSI, setbacks)", AnalysisStep.State.PENDING));
        steps.add(new AnalysisStep("Government & HYDRA/GHMC rules", AnalysisStep.State.PENDING));
        steps.add(new AnalysisStep("Generating report", AnalysisStep.State.PENDING));
        return steps;
    }

    public static RiskStatus getOverallStatus() {
        return RiskStatus.CAUTION;
    }

    public static List<RiskCardItem> getOverviewCards() {
        List<RiskCardItem> list = new ArrayList<>();
        list.add(new RiskCardItem(R.drawable.ic_water, "Water-body risk", "Moderate", RiskStatus.CAUTION));
        list.add(new RiskCardItem(R.drawable.ic_flood, "Flood risk", "Low", RiskStatus.SAFE));
        list.add(new RiskCardItem(R.drawable.ic_drain, "Drainage risk", "High", RiskStatus.HIGH_RISK));
        list.add(new RiskCardItem(R.drawable.ic_ftl, "FTL / Buffer", "Verification Required", RiskStatus.VERIFICATION_REQUIRED));
        list.add(new RiskCardItem(R.drawable.ic_landuse, "Land use / Zoning", "Residential", RiskStatus.SAFE));
        list.add(new RiskCardItem(R.drawable.ic_document, "Building rules", "Verification Required", RiskStatus.VERIFICATION_REQUIRED));
        return list;
    }

    public static List<KeyValueItem> getEnvironmentalDetails() {
        List<KeyValueItem> list = new ArrayList<>();
        list.add(new KeyValueItem("Nearby Water Bodies", "0.8 km · Durgam Cheruvu", R.drawable.ic_water));
        list.add(new KeyValueItem("Flood Risk", "Low", R.drawable.ic_flood));
        list.add(new KeyValueItem("Drainage / Nala", "High", R.drawable.ic_drain));
        list.add(new KeyValueItem("FTL / Buffer", "Verification Required", R.drawable.ic_ftl));
        list.add(new KeyValueItem("Terrain / Elevation", "Slightly low-lying", R.drawable.ic_elevation));
        list.add(new KeyValueItem("Groundwater Level", "Normal", R.drawable.ic_groundwater));
        return list;
    }

    public static List<KeyValueItem> getLandUseZoning() {
        List<KeyValueItem> list = new ArrayList<>();
        list.add(new KeyValueItem("Zone", "Residential (R1)"));
        list.add(new KeyValueItem("Permitted Use", "Residential Buildings"));
        list.add(new KeyValueItem("Prohibited Use", "Industries, Hazardous Activities"));
        list.add(new KeyValueItem("HMDA Zone", "Western Region"));
        return list;
    }

    public static List<KeyValueItem> getGovernmentRules() {
        List<KeyValueItem> list = new ArrayList<>();
        list.add(new KeyValueItem("GHMC Limits", "Inside GHMC"));
        list.add(new KeyValueItem("HYDRA Restrictions", "No major restriction found"));
        list.add(new KeyValueItem("Special Notes", "Check latest regulations before construction"));
        return list;
    }

    public static List<KeyValueItem> getSetbacksMargins() {
        List<KeyValueItem> list = new ArrayList<>();
        list.add(new KeyValueItem("Front Setback", "Minimum 15 ft"));
        list.add(new KeyValueItem("Side Setback", "Minimum 6 ft"));
        list.add(new KeyValueItem("Rear Setback", "Minimum 6 ft"));
        return list;
    }

    public static List<KeyValueItem> getFarFsi() {
        List<KeyValueItem> list = new ArrayList<>();
        list.add(new KeyValueItem("Permissible FAR / FSI", "2.0"));
        list.add(new KeyValueItem("Proposed Floors", "3"));
        list.add(new KeyValueItem("Status", "Within preliminary limits"));
        return list;
    }

    public static List<KeyValueItem> getHeightLimits() {
        List<KeyValueItem> list = new ArrayList<>();
        list.add(new KeyValueItem("Permissible Height", "~11 m for 3 floors"));
        list.add(new KeyValueItem("High-rise Rules", "Not Applicable"));
        return list;
    }

    public static List<MapLayer> getEnvironmentalLayers() {
        List<MapLayer> list = new ArrayList<>();
        list.add(new MapLayer(R.drawable.ic_flood, "Rainfall", true));
        list.add(new MapLayer(R.drawable.ic_flood, "Flood Risk", true));
        list.add(new MapLayer(R.drawable.ic_water, "Water Bodies", true));
        list.add(new MapLayer(R.drawable.ic_drain, "Drainage / Nala", false));
        list.add(new MapLayer(R.drawable.ic_ftl, "FTL Buffer", true));
        list.add(new MapLayer(R.drawable.ic_groundwater, "Groundwater Level", false));
        list.add(new MapLayer(R.drawable.ic_terrain, "Terrain / Elevation", false));
        list.add(new MapLayer(R.drawable.ic_slope, "Slope Analysis", false));
        return list;
    }

    public static List<MapLayer> getPlanningLayers() {
        List<MapLayer> list = new ArrayList<>();
        list.add(new MapLayer(R.drawable.ic_landuse, "Land Use / Zoning", true));
        list.add(new MapLayer(R.drawable.ic_building, "Building Rules", false));
        list.add(new MapLayer(R.drawable.ic_hydra, "HYDRA Restrictions", false));
        return list;
    }

    public static List<MapLayer> getBaseMapLayers() {
        List<MapLayer> list = new ArrayList<>();
        list.add(new MapLayer(R.drawable.ic_map, "Satellite", true));
        list.add(new MapLayer(R.drawable.ic_map, "Terrain", false));
        list.add(new MapLayer(R.drawable.ic_map, "Roads Only", false));
        return list;
    }

    public static List<LegendItem> getFloodLegend() {
        List<LegendItem> list = new ArrayList<>();
        list.add(new LegendItem(R.color.status_high_risk, "High Risk"));
        list.add(new LegendItem(R.color.status_caution, "Moderate Risk"));
        list.add(new LegendItem(R.color.status_safe, "Low Risk"));
        list.add(new LegendItem(R.color.teal, "Water Body"));
        return list;
    }

    private static final List<SavedLocationItem> SAVED_LOCATIONS = new ArrayList<>(Arrays.asList(
            new SavedLocationItem("Gachibowli, Hyderabad", "17.4432, 78.3489", RiskStatus.CAUTION),
            new SavedLocationItem("Miyapur, Hyderabad", "17.5234, 78.3456", RiskStatus.SAFE),
            new SavedLocationItem("Kondapur, Hyderabad", "17.4601, 78.3722", RiskStatus.VERIFICATION_REQUIRED)
    ));

    public static List<SavedLocationItem> getSavedLocations() {
        return SAVED_LOCATIONS;
    }

    public static void removeSavedLocation(SavedLocationItem item) {
        SAVED_LOCATIONS.remove(item);
    }

    public static List<ReportItem> getReports() {
        List<ReportItem> list = new ArrayList<>();
        list.add(new ReportItem("Gachibowli, Hyderabad", "07 Sep 2026", RiskStatus.CAUTION));
        list.add(new ReportItem("Miyapur, Hyderabad", "28 Aug 2026", RiskStatus.SAFE));
        list.add(new ReportItem("Kondapur, Hyderabad", "10 Aug 2026", RiskStatus.HIGH_RISK));
        return list;
    }

    public static List<DatasetItem> getDatasets() {
        List<DatasetItem> list = new ArrayList<>();
        list.add(new DatasetItem(R.drawable.ic_water, "Water Bodies", "Lakes, rivers, tanks", "Available"));
        list.add(new DatasetItem(R.drawable.ic_flood, "Flood Risk", "Historical flood data", "Available"));
        list.add(new DatasetItem(R.drawable.ic_drain, "Drainage / Nala", "Nala & drainage network", "Available"));
        list.add(new DatasetItem(R.drawable.ic_ftl, "FTL / Buffer", "HMDA boundaries & buffers", "Available"));
        list.add(new DatasetItem(R.drawable.ic_landuse, "Land Use / Zoning", "HMDA land use zones", "Available"));
        list.add(new DatasetItem(R.drawable.ic_groundwater, "Groundwater", "Groundwater level data", "Partial"));
        list.add(new DatasetItem(R.drawable.ic_flood, "Rainfall", "IMD rainfall records", "Available"));
        list.add(new DatasetItem(R.drawable.ic_document, "Building Rules", "GHMC/HMDA rule set", "Available"));
        return list;
    }

    public static String getAnalysisDate() {
        return "07 Sep 2026, 10:24 AM";
    }
}