package com.nirman.app.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;
import com.nirman.app.R;
import com.nirman.app.adapters.ResultCardAdapter;
import com.nirman.app.db.ReportEntity;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.models.BuildingRulesDto;
import com.nirman.app.models.RestrictionDto;
import com.nirman.app.models.RiskCardItem;
import com.nirman.app.models.RiskDetail;
import com.nirman.app.repository.ApiCallback;
import com.nirman.app.repository.NirmanRepository;
import com.nirman.app.utils.Constants;
import com.nirman.app.utils.FormatUtils;
import com.nirman.app.utils.RiskLevel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ResultActivity extends AppCompatActivity {

    public static final String EXTRA_RESPONSE_JSON = "extra_response_json";

    private final Gson gson = new Gson();
    private NirmanRepository repository;

    private double latitude, longitude, plotArea, roadWidth;
    private int floors;
    private String address, plotUnit, roadWidthUnit, buildingType;

    private AnalyzeResponse response;
    private long loadedReportId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        repository = NirmanRepository.getInstance(this);
        findViewById(R.id.button_back).setOnClickListener(v -> finish());

        long reportId = getIntent().getLongExtra(Constants.EXTRA_REPORT_ID, -1);
        if (reportId > 0) {
            loadReportFromDb(reportId);
        } else {
            readPlotExtras();
            String json = getIntent().getStringExtra(EXTRA_RESPONSE_JSON);
            if (json != null) {
                response = gson.fromJson(json, AnalyzeResponse.class);
                renderResult();
            } else {
                Toast.makeText(this, R.string.no_gis_result, Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void loadReportFromDb(long id) {
        repository.getReportById(id, new ApiCallback<ReportEntity>() {
            @Override
            public void onSuccess(ReportEntity report) {
                runOnUiThread(() -> {
                    if (report == null) {
                        Toast.makeText(ResultActivity.this, R.string.no_gis_result, Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }
                    loadedReportId = report.id;
                    latitude = report.latitude;
                    longitude = report.longitude;
                    address = report.address;
                    response = gson.fromJson(report.responseJson, AnalyzeResponse.class);

                    if (report.plotDetailsJson != null) {
                        Map<?, ?> details = gson.fromJson(report.plotDetailsJson, Map.class);
                        if (details != null) {
                            plotArea = asDouble(details.get("plotArea"));
                            roadWidth = asDouble(details.get("roadWidth"));
                            floors = (int) asDouble(details.get("floors"));
                            plotUnit = String.valueOf(details.get("plotUnit"));
                            roadWidthUnit = String.valueOf(details.get("roadWidthUnit"));
                            buildingType = String.valueOf(details.get("buildingType"));
                        }
                    }
                    renderResult();
                });
            }

            @Override
            public void onError(String userMessage) {
                runOnUiThread(() -> Toast.makeText(ResultActivity.this, userMessage, Toast.LENGTH_LONG).show());
            }
        });
    }

    private double asDouble(Object value) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private void readPlotExtras() {
        Intent intent = getIntent();
        latitude = intent.getDoubleExtra(Constants.EXTRA_LATITUDE, Constants.DEFAULT_LAT);
        longitude = intent.getDoubleExtra(Constants.EXTRA_LONGITUDE, Constants.DEFAULT_LNG);
        address = intent.getStringExtra(Constants.EXTRA_ADDRESS);
        plotArea = intent.getDoubleExtra(Constants.EXTRA_PLOT_AREA, 0);
        plotUnit = intent.getStringExtra(Constants.EXTRA_PLOT_UNIT);
        roadWidth = intent.getDoubleExtra(Constants.EXTRA_ROAD_WIDTH, 0);
        roadWidthUnit = intent.getStringExtra(Constants.EXTRA_ROAD_WIDTH_UNIT);
        floors = intent.getIntExtra(Constants.EXTRA_FLOORS, 0);
        buildingType = intent.getStringExtra(Constants.EXTRA_BUILDING_TYPE);
    }

    private void renderResult() {
        if (response == null) {
            Toast.makeText(this, R.string.no_gis_result, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        renderBanner();
        renderCards();
        renderBuildingFeasibility();
        renderExplanationAndWarnings();

        findViewById(R.id.button_view_on_map).setOnClickListener(v -> openMap());
        findViewById(R.id.button_save_report).setOnClickListener(v -> saveReport());
        findViewById(R.id.button_full_report).setOnClickListener(v -> showFullReport());
    }

    private void renderBanner() {
        RiskLevel level = RiskLevel.from(response.siteStatus);

        View banner = findViewById(R.id.banner_status);
        banner.setBackgroundResource(level.bannerDrawableRes());

        ImageView iconStatus = findViewById(R.id.icon_status);
        iconStatus.setImageResource(level == RiskLevel.HIGH ? R.drawable.ic_error
                : level == RiskLevel.GOOD ? R.drawable.ic_check_circle : R.drawable.ic_warning);
        iconStatus.setColorFilter(ContextCompat.getColor(this, level.colorRes()));

        TextView textStatus = findViewById(R.id.text_status);
        textStatus.setText(level.displayLabel(this));
        textStatus.setTextColor(ContextCompat.getColor(this, level.colorRes()));

        TextView textScore = findViewById(R.id.text_score);
        textScore.setText(getString(R.string.score_format, response.overallScore));

        TextView textRecommendation = findViewById(R.id.text_recommendation);
        textRecommendation.setText(!response.recommendations.isEmpty()
                ? response.recommendations.get(0) : "");

        ProgressBar progressScore = findViewById(R.id.progress_score);
        progressScore.setProgress(response.overallScore);
        progressScore.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(this, level.colorRes())));
    }

    private void renderCards() {
        List<RiskCardItem> items = new ArrayList<>();

        items.add(waterCard());
        items.add(drainageCard());
        items.add(floodCard());
        items.add(elevationCard());
        items.add(ftlCard());
        items.add(landUseCard());
        items.add(hydraCard());
        items.add(buildingRulesCard());
        items.add(setbacksCard());
        items.add(hazardsCard());

        RecyclerView recyclerCards = findViewById(R.id.recycler_cards);
        recyclerCards.setLayoutManager(new LinearLayoutManager(this));
        recyclerCards.setAdapter(new ResultCardAdapter(items, this::showCardDetail));
    }

    private RiskCardItem waterCard() {
        RiskDetail d = response.waterRisk;
        RiskLevel level = RiskLevel.from(d != null ? d.level : null);
        String status = d != null && d.level != null ? d.level : "Not available";
        String distance = d != null ? FormatUtils.distance(d.getDistance()) : "Unknown";
        String source = d != null ? d.getNearestFeature() : null;
        return new RiskCardItem(getString(R.string.card_water), R.drawable.ic_water, level, status,
                "Proximity of the plot to mapped water bodies (lakes, rivers, ponds, reservoirs).",
                status, distance, FormatUtils.orDash(source),
                firstReasonContaining("water body"), "Confirm the current water-body boundary and any buffer requirement with the local irrigation/revenue authority.");
    }

    private RiskCardItem drainageCard() {
        RiskDetail d = response.drainageRisk;
        RiskLevel level = RiskLevel.from(d != null ? d.level : null);
        String status = d != null && d.level != null ? d.level : "Not available";
        String distance = d != null ? FormatUtils.distance(d.getDistance()) : "Unknown";
        String source = d != null ? d.getNearestFeature() : null;
        return new RiskCardItem(getString(R.string.card_drainage), R.drawable.ic_drain, level, status,
                "Proximity of the plot to mapped drainage channels / nalas.",
                status, distance, FormatUtils.orDash(source),
                firstReasonContaining("drain"), "Confirm the current nala boundary and buffer requirement with GHMC/HYDRA before proceeding.");
    }

    private RiskCardItem floodCard() {
        RiskDetail d = response.floodRisk;
        RiskLevel level = RiskLevel.from(d != null ? d.level : null);
        String status = d != null && d.level != null ? d.level : "Not available";
        String source = d != null ? d.source : null;
        return new RiskCardItem(getString(R.string.card_flood), R.drawable.ic_flood, level, status,
                "Whether the plot falls inside a documented flood or waterlogging hazard area.",
                status, "-", FormatUtils.orDash(source),
                firstReasonContaining("flood"), "Check historical waterlogging records for this locality with GHMC/HMDA.");
    }

    private RiskCardItem elevationCard() {
        return new RiskCardItem(getString(R.string.card_elevation), R.drawable.ic_elevation, RiskLevel.UNKNOWN,
                "Not available",
                "Ground elevation and slope at the plot.",
                "Not available",
                "-", "-",
                response.terrain != null ? response.terrain.note : "No DEM/raster elevation source is loaded in the backend.",
                "Commission a site survey for elevation and slope before finalizing the design.");
    }

    private RiskCardItem ftlCard() {
        RestrictionDto restriction = firstRestriction();
        RiskLevel level;
        String status;
        String note;
        if (restriction == null) {
            level = RiskLevel.UNKNOWN;
            status = "Not available";
            note = "No FTL/restricted-area GIS layer found in the database.";
        } else if (Boolean.TRUE.equals(restriction.insideRestrictedArea)) {
            level = RiskLevel.HIGH;
            status = "Restricted";
            note = "Location falls inside an FTL/restricted-area polygon on file.";
        } else if (restriction.status != null) {
            level = RiskLevel.UNKNOWN;
            status = "Verification Required";
            note = restriction.status;
        } else {
            level = RiskLevel.CAUTION;
            status = "Verification Required";
            note = restriction.note != null ? restriction.note : "Not inside any mapped FTL/restricted polygon, but coverage may be partial.";
        }
        return new RiskCardItem(getString(R.string.card_ftl), R.drawable.ic_ftl, level, status,
                "Whether the plot falls inside a Full Tank Level (FTL), buffer, or other restricted-area polygon.",
                status, "-", restriction != null ? FormatUtils.orDash(restriction.source) : "Not available",
                note, "Verify FTL/buffer status directly with HYDRA/Irrigation Department before construction.");
    }

    private RiskCardItem hydraCard() {
        // The backend classifies FTL/buffer and HYDRA-type restrictions under the same
        // "ftl" keyword category (see NirmanConfig.ftl in App.java), so this card reflects
        // the same restrictions list as the FTL/Buffer card above.
        RestrictionDto restriction = firstRestriction();
        RiskLevel level = restriction != null && Boolean.TRUE.equals(restriction.insideRestrictedArea)
                ? RiskLevel.HIGH : RiskLevel.CAUTION;
        String status = restriction == null ? "Not available"
                : Boolean.TRUE.equals(restriction.insideRestrictedArea) ? "Risk" : "Verification Required";
        return new RiskCardItem(getString(R.string.card_hydra), R.drawable.ic_hydra, level, status,
                "Government/HYDRA restrictions, drawn from the same FTL/restricted-area dataset checked above.",
                status, "-", restriction != null ? FormatUtils.orDash(restriction.source) : "Not available",
                "HYDRA-type restrictions are tracked together with FTL/buffer zones in this dataset.",
                "Confirm with HYDRA/GHMC/HMDA directly, since coverage of government restriction layers is often partial.");
    }

    private RiskCardItem landUseCard() {
        String classification = response.landUse != null ? response.landUse.classificationAsText() : null;
        RiskLevel level = classification == null ? RiskLevel.UNKNOWN : RiskLevel.from(classification);
        String status = classification != null ? classification : "Not available";
        return new RiskCardItem(getString(R.string.card_landuse), R.drawable.ic_landuse, level, status,
                "The zoning/land-use classification of the plot from the land-use GIS layer.",
                status, "-", response.landUse != null ? FormatUtils.orDash(response.landUse.source) : "Not available",
                response.landUse != null ? response.landUse.note : "No land-use/zoning layer found.",
                "Confirm current zoning with the town planning section of GHMC/HMDA.");
    }

    private RiskCardItem buildingRulesCard() {
        BuildingRulesDto rules = response.buildingRules;
        boolean found = rules != null && rules.source != null;
        RiskLevel level = found ? RiskLevel.GOOD : RiskLevel.CAUTION;
        String status = found ? "Applicable" : "Verification Required";
        return new RiskCardItem(getString(R.string.card_building_rules), R.drawable.ic_building, level, status,
                "Applicable FAR/FSI and maximum height rules discovered from the backend's rules dataset.",
                status, rules != null ? FormatUtils.orDash(rules.farFsi) : "Not available",
                rules != null ? FormatUtils.orDash(rules.source) : "Not available",
                found ? "A matching building-rules table was found for this road width." : "No building-rules table could be matched to the plot's road width/area.",
                "Confirm applicable FAR/FSI with the local town planning office.");
    }

    private RiskCardItem setbacksCard() {
        BuildingRulesDto rules = response.buildingRules;
        boolean found = rules != null && rules.setback != null && !rules.setback.contains("Cannot determine");
        RiskLevel level = found ? RiskLevel.GOOD : RiskLevel.CAUTION;
        String status = found ? "Compliant" : "Verification Required";
        return new RiskCardItem(getString(R.string.card_setbacks), R.drawable.ic_setback, level, status,
                "Required setback for the plot's road width, compared against the entered road width.",
                status, roadWidth > 0 ? (roadWidth + " " + FormatUtils.orDash(roadWidthUnit)) : "Not specified",
                rules != null ? FormatUtils.orDash(rules.source) : "Not available",
                found ? "A setback rule was found matching this road width." : "No setback rule could be matched to the plot's road width.",
                "Confirm the exact setback requirement with the sanctioning authority before finalizing the plan.");
    }

    private RiskCardItem hazardsCard() {
        String flood = response.naturalHazards != null ? response.naturalHazards.flood : null;
        String landslide = response.naturalHazards != null ? response.naturalHazards.landslide : null;
        String seismic = response.naturalHazards != null ? response.naturalHazards.seismic : null;
        String worst = worstOf(flood, landslide, seismic);
        RiskLevel level = RiskLevel.from(worst);
        String summary = String.format(Locale.US, "Flood: %s, Landslide: %s, Seismic: %s",
                FormatUtils.orDash(flood), FormatUtils.orDash(landslide), FormatUtils.orDash(seismic));
        return new RiskCardItem(getString(R.string.card_hazards), R.drawable.ic_hazard, level,
                worst != null ? worst : "Not available",
                "Documented flood, landslide and seismic hazard layers, each checked independently.",
                summary, "-", "-",
                "Shows the highest-severity hazard among flood, landslide and seismic layers on file.",
                "Cross-check with the district disaster management authority for the latest hazard maps.");
    }

    private String worstOf(String... levels) {
        String worst = null;
        for (String l : levels) {
            if ("HIGH".equalsIgnoreCase(l)) return "HIGH";
            if ("LOW".equalsIgnoreCase(l) && worst == null) worst = "LOW";
            if (l != null && worst == null) worst = l;
        }
        return worst;
    }

    private RestrictionDto firstRestriction() {
        if (response.restrictions == null || response.restrictions.isEmpty()) return null;
        return response.restrictions.get(0);
    }

    private String firstReasonContaining(String keyword) {
        if (response.reasons == null) return "No specific reason recorded.";
        for (String reason : response.reasons) {
            if (reason != null && reason.toLowerCase(Locale.US).contains(keyword)) return reason;
        }
        return "No specific reason recorded for this parameter.";
    }

    private void renderBuildingFeasibility() {
        setRow(R.id.row_plot_area, getString(R.string.label_plot_area),
                plotArea > 0 ? (formatNumber(plotArea) + " " + FormatUtils.orDash(plotUnit)) : "Not specified");
        setRow(R.id.row_road_width, getString(R.string.label_road_width_result),
                roadWidth > 0 ? (formatNumber(roadWidth) + " " + FormatUtils.orDash(roadWidthUnit)) : "Not specified");
        setRow(R.id.row_floors, getString(R.string.label_proposed_floors),
                floors > 0 ? String.valueOf(floors) : "Not specified");

        BuildingRulesDto rules = response.buildingRules;
        setRow(R.id.row_far_fsi, getString(R.string.label_far_fsi), rules != null ? FormatUtils.orDash(rules.farFsi) : getString(R.string.not_available));
        setRow(R.id.row_floor_limit, getString(R.string.label_floor_limit), rules != null ? FormatUtils.orDash(rules.floorLimit) : getString(R.string.not_available));
        setRow(R.id.row_setback, getString(R.string.label_setback), rules != null ? FormatUtils.orDash(rules.setback) : getString(R.string.not_available));
    }

    private String formatNumber(double value) {
        if (value == Math.floor(value)) return String.format(Locale.US, "%.0f", value);
        return String.format(Locale.US, "%.2f", value);
    }

    private void setRow(int includeId, String key, String value) {
        View row = findViewById(includeId);
        ((TextView) row.findViewById(R.id.text_key)).setText(key);
        ((TextView) row.findViewById(R.id.text_value)).setText(value);
    }

    private void renderExplanationAndWarnings() {
        TextView textExplanation = findViewById(R.id.text_explanation);
        if (response.reasons != null && !response.reasons.isEmpty()) {
            textExplanation.setText(String.join("\n\n", response.reasons));
        } else {
            textExplanation.setText("No specific risk factors were flagged for this location based on the datasets currently available.");
        }

        View cardWarnings = findViewById(R.id.card_warnings);
        TextView textWarnings = findViewById(R.id.text_warnings);
        if (response.warnings != null && !response.warnings.isEmpty()) {
            cardWarnings.setVisibility(View.VISIBLE);
            textWarnings.setText(String.join("\n\n", response.warnings));
        } else {
            cardWarnings.setVisibility(View.GONE);
        }

        TextView textDisclaimer = findViewById(R.id.text_disclaimer);
        textDisclaimer.setText(response.disclaimer != null ? response.disclaimer
                : getString(R.string.profile_disclaimer_body));
    }

    private void showCardDetail(RiskCardItem item) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_card_detail, null);
        dialog.setContentView(view);

        ((TextView) view.findViewById(R.id.text_detail_title)).setText(item.title);

        TextView chip = view.findViewById(R.id.chip_detail_status);
        chip.setText(item.statusLabel);
        chip.setBackgroundResource(item.level.chipDrawableRes());
        chip.setTextColor(ContextCompat.getColor(this, item.level.colorRes()));

        ((TextView) view.findViewById(R.id.text_detail_checked)).setText(item.whatChecked);
        ((TextView) view.findViewById(R.id.text_detail_distance)).setText(item.distanceOrValue);
        ((TextView) view.findViewById(R.id.text_detail_source)).setText(item.source);
        ((TextView) view.findViewById(R.id.text_detail_reason)).setText(item.whyFlagged);
        ((TextView) view.findViewById(R.id.text_detail_verify)).setText(item.whatToVerify);

        view.findViewById(R.id.button_close_detail).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void saveReport() {
        ReportEntity report = new ReportEntity();
        report.latitude = latitude;
        report.longitude = longitude;
        report.address = address;
        report.siteStatus = response.siteStatus;
        report.overallScore = response.overallScore;
        report.responseJson = gson.toJson(response);
        report.createdAtMillis = System.currentTimeMillis();

        Map<String, Object> plotDetails = new LinkedHashMap<>();
        plotDetails.put("plotArea", plotArea);
        plotDetails.put("plotUnit", plotUnit);
        plotDetails.put("roadWidth", roadWidth);
        plotDetails.put("roadWidthUnit", roadWidthUnit);
        plotDetails.put("floors", floors);
        plotDetails.put("buildingType", buildingType);
        report.plotDetailsJson = gson.toJson(plotDetails);

        repository.saveReport(report, new ApiCallback<Long>() {
            @Override
            public void onSuccess(Long result) {
                runOnUiThread(() -> Toast.makeText(ResultActivity.this, "Report saved", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onError(String userMessage) {
                runOnUiThread(() -> Toast.makeText(ResultActivity.this, userMessage, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void showFullReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Overall status: ").append(response.siteStatus).append(" (Score ").append(response.overallScore).append("/100)\n\n");

        if (response.reasons != null && !response.reasons.isEmpty()) {
            sb.append("Reasons:\n");
            for (String r : response.reasons) sb.append("\u2022 ").append(r).append("\n");
            sb.append("\n");
        }
        if (response.warnings != null && !response.warnings.isEmpty()) {
            sb.append("Data gaps & warnings:\n");
            for (String w : response.warnings) sb.append("\u2022 ").append(w).append("\n");
            sb.append("\n");
        }
        if (response.recommendations != null && !response.recommendations.isEmpty()) {
            sb.append("Recommendations:\n");
            for (String r : response.recommendations) sb.append("\u2022 ").append(r).append("\n");
            sb.append("\n");
        }
        sb.append(response.disclaimer != null ? response.disclaimer : "");

        new AlertDialog.Builder(this)
                .setTitle(R.string.view_full_report)
                .setMessage(sb.toString())
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private void openMap() {
        Intent intent = new Intent(this, MapLayersActivity.class);
        intent.putExtra(Constants.EXTRA_LATITUDE, latitude);
        intent.putExtra(Constants.EXTRA_LONGITUDE, longitude);
        intent.putExtra(Constants.EXTRA_ADDRESS, address);

        ArrayList<String> legend = new ArrayList<>();
        if (response.waterRisk != null && response.waterRisk.getNearestFeature() != null) {
            legend.add("Water body: " + response.waterRisk.getNearestFeature()
                    + " (" + FormatUtils.distance(response.waterRisk.getDistance()) + ")");
        }
        if (response.drainageRisk != null && response.drainageRisk.getNearestFeature() != null) {
            legend.add("Drainage: " + response.drainageRisk.getNearestFeature()
                    + " (" + FormatUtils.distance(response.drainageRisk.getDistance()) + ")");
        }
        RestrictionDto restriction = firstRestriction();
        if (restriction != null && restriction.source != null) {
            legend.add("FTL/Restricted: " + restriction.source);
        }
        intent.putStringArrayListExtra(MapLayersActivity.EXTRA_LEGEND, legend);
        startActivity(intent);
    }
}
