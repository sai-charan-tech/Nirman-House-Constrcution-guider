package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.gson.Gson;
import com.nirman.app.R;
import com.nirman.app.adapters.AnalysisStepAdapter;
import com.nirman.app.models.AnalysisStep;
import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.models.RiskDetail;
import com.nirman.app.utils.Constants;
import com.nirman.app.viewmodel.AnalyzeViewModel;

import java.util.ArrayList;
import java.util.List;

public class AnalyzingActivity extends AppCompatActivity {

    private final List<AnalysisStep> steps = new ArrayList<>();
    private AnalysisStepAdapter adapter;
    private TextView textProgress;
    private ProgressBar progressBar;
    private View footerNote;
    private View groupError;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int animatedIndex = 0;
    private boolean responseArrived = false;

    private AnalyzeViewModel viewModel;
    private double latitude, longitude, plotArea, roadWidth;
    private int floors;
    private String address, plotUnit, roadWidthUnit, buildingType, constructionType, purpose;
    private boolean basement, existingStructure;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analyzing);

        readExtras();

        findViewById(R.id.button_back).setOnClickListener(v -> finish());

        textProgress = findViewById(R.id.text_progress);
        progressBar = findViewById(R.id.progress_bar);
        footerNote = findViewById(R.id.footer_note);
        groupError = findViewById(R.id.group_error);
        RecyclerView recyclerSteps = findViewById(R.id.recycler_steps);

        MaterialButton retryButton = findViewById(R.id.button_retry);
        retryButton.setOnClickListener(v -> {
            groupError.setVisibility(View.GONE);
            footerNote.setVisibility(View.VISIBLE);
            startAnalysis();
        });

        buildSteps();
        adapter = new AnalysisStepAdapter(steps);
        recyclerSteps.setLayoutManager(new LinearLayoutManager(this));
        recyclerSteps.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(AnalyzeViewModel.class);
        viewModel.result.observe(this, this::onAnalysisComplete);
        viewModel.error.observe(this, this::onAnalysisError);

        startAnalysis();
    }

    private void readExtras() {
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
        constructionType = intent.getStringExtra(Constants.EXTRA_CONSTRUCTION_TYPE);
        purpose = intent.getStringExtra(Constants.EXTRA_PURPOSE);
        basement = intent.getBooleanExtra(Constants.EXTRA_BASEMENT, false);
        existingStructure = intent.getBooleanExtra(Constants.EXTRA_EXISTING_STRUCTURE, false);
    }

    private void buildSteps() {
        steps.clear();
        String[] labels = {
                getString(R.string.step_water), getString(R.string.step_ftl),
                getString(R.string.step_drainage), getString(R.string.step_flood),
                getString(R.string.step_elevation), getString(R.string.step_landuse),
                getString(R.string.step_groundwater), getString(R.string.step_hydra),
                getString(R.string.step_building_rules), getString(R.string.step_setbacks),
                getString(R.string.step_hazards), getString(R.string.step_final)
        };
        for (String label : labels) {
            steps.add(new AnalysisStep(label, AnalysisStep.State.PENDING));
        }
    }

    private void startAnalysis() {
        responseArrived = false;
        animatedIndex = 0;
        for (AnalysisStep step : steps) {
            step.state = AnalysisStep.State.PENDING;
        }
        if (adapter != null) adapter.notifyDataSetChanged();
        progressBar.setProgress(0);

        // Plot & building details are collected for the user's own record and for display
        // on the Result screen, but the backend's /api/nirman/analyze endpoint only accepts
        // latitude, longitude, plotArea, roadWidth, plotUnit and buildingType - see AnalyzeRequest.
        AnalyzeRequest request = new AnalyzeRequest(latitude, longitude, plotArea, roadWidth, plotUnit, buildingType);
        viewModel.analyze(request);

        animateNextStep();
    }

    /** Purely a UI liveliness animation for the single in-flight /analyze call - never invents a result. */
    private void animateNextStep() {
        if (responseArrived || animatedIndex >= steps.size()) return;

        if (animatedIndex > 0) {
            steps.get(animatedIndex - 1).state = AnalysisStep.State.COMPLETED;
            adapter.notifyStepChanged(animatedIndex - 1);
        }
        steps.get(animatedIndex).state = AnalysisStep.State.ANALYZING;
        adapter.notifyStepChanged(animatedIndex);

        int shown = animatedIndex + 1;
        textProgress.setText(getString(R.string.analyzing_progress_format, shown, steps.size()));
        progressBar.setProgress((int) (shown * 100.0 / steps.size()));

        animatedIndex++;
        handler.postDelayed(this::animateNextStep, 500);
    }

    private void onAnalysisComplete(AnalyzeResponse response) {
        if (response == null || responseArrived) return;
        responseArrived = true;
        handler.removeCallbacksAndMessages(null);

        finalizeStepsFromResponse(response);
        progressBar.setProgress(100);
        textProgress.setText(getString(R.string.analyzing_progress_format, steps.size(), steps.size()));

        handler.postDelayed(() -> goToResult(response), 500);
    }

    private void finalizeStepsFromResponse(AnalyzeResponse response) {
        setStepState(0, levelToState(response.waterRisk));
        boolean ftlFlagged = false;
        if (response.restrictions != null) {
            for (com.nirman.app.models.RestrictionDto r : response.restrictions) {
                if (Boolean.TRUE.equals(r.insideRestrictedArea)) {
                    ftlFlagged = true;
                    break;
                }
            }
        }
        setStepState(1, ftlFlagged ? AnalysisStep.State.WARNING : AnalysisStep.State.COMPLETED);
        setStepState(2, levelToState(response.drainageRisk));
        setStepState(3, levelToState(response.floodRisk));
        setStepState(4, response.terrain != null && "Not available".equalsIgnoreCase(response.terrain.elevation)
                ? AnalysisStep.State.WARNING : AnalysisStep.State.COMPLETED);
        setStepState(5, response.landUse != null && response.landUse.classificationAsText() != null
                ? AnalysisStep.State.COMPLETED : AnalysisStep.State.WARNING);
        setStepState(6, AnalysisStep.State.WARNING); // groundwater/environment is not modeled by the backend yet
        setStepState(7, ftlFlagged ? AnalysisStep.State.WARNING : AnalysisStep.State.COMPLETED);
        setStepState(8, response.buildingRules != null && response.buildingRules.source != null
                ? AnalysisStep.State.COMPLETED : AnalysisStep.State.WARNING);
        setStepState(9, response.buildingRules != null && response.buildingRules.setback != null
                && !response.buildingRules.setback.contains("Cannot determine")
                ? AnalysisStep.State.COMPLETED : AnalysisStep.State.WARNING);
        boolean hazardHigh = response.naturalHazards != null && (
                "HIGH".equalsIgnoreCase(response.naturalHazards.flood)
                        || "HIGH".equalsIgnoreCase(response.naturalHazards.landslide)
                        || "HIGH".equalsIgnoreCase(response.naturalHazards.seismic));
        setStepState(10, hazardHigh ? AnalysisStep.State.WARNING : AnalysisStep.State.COMPLETED);
        setStepState(11, "RED".equals(response.siteStatus) ? AnalysisStep.State.WARNING : AnalysisStep.State.COMPLETED);
        adapter.notifyDataSetChanged();
    }

    private AnalysisStep.State levelToState(RiskDetail detail) {
        if (detail == null || detail.level == null) return AnalysisStep.State.WARNING;
        switch (detail.level.toUpperCase()) {
            case "HIGH":
                return AnalysisStep.State.FAILED;
            case "MODERATE":
            case "UNKNOWN":
                return AnalysisStep.State.WARNING;
            case "LOW":
                return AnalysisStep.State.COMPLETED;
            default:
                return AnalysisStep.State.WARNING;
        }
    }

    private void setStepState(int index, AnalysisStep.State state) {
        if (index >= 0 && index < steps.size()) {
            steps.get(index).state = state;
        }
    }

    private void onAnalysisError(String message) {
        if (message == null || responseArrived) return;
        responseArrived = true;
        handler.removeCallbacksAndMessages(null);
        footerNote.setVisibility(View.GONE);
        groupError.setVisibility(View.VISIBLE);
        TextView errorBody = findViewById(R.id.text_error_body);
        errorBody.setText(message);
    }

    private void goToResult(AnalyzeResponse response) {
        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra(Constants.EXTRA_LATITUDE, latitude);
        intent.putExtra(Constants.EXTRA_LONGITUDE, longitude);
        intent.putExtra(Constants.EXTRA_ADDRESS, address);
        intent.putExtra(Constants.EXTRA_PLOT_AREA, plotArea);
        intent.putExtra(Constants.EXTRA_PLOT_UNIT, plotUnit);
        intent.putExtra(Constants.EXTRA_ROAD_WIDTH, roadWidth);
        intent.putExtra(Constants.EXTRA_ROAD_WIDTH_UNIT, roadWidthUnit);
        intent.putExtra(Constants.EXTRA_FLOORS, floors);
        intent.putExtra(Constants.EXTRA_BUILDING_TYPE, buildingType);
        intent.putExtra(ResultActivity.EXTRA_RESPONSE_JSON, new Gson().toJson(response));
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
