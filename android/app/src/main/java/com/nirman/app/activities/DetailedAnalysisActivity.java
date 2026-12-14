package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.nirman.app.R;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.utils.AnalysisSession;
import com.nirman.app.utils.MockDataProvider;
import com.nirman.app.utils.ResultDataMapper;
import com.nirman.app.utils.ViewUtils;

public class DetailedAnalysisActivity extends AppCompatActivity {

    private LinearLayout container;
    private AnalyzeResponse response;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detailed_analysis);

        response = AnalysisSession.getLastResponse();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        container = findViewById(R.id.contentContainer);

        TabLayout tabs = findViewById(R.id.tabs);
        showEnvironmental();

        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 1: showRegulatorySummary(); break;
                    case 2: showBuildingRulesSummary(); break;
                    default: showEnvironmental();
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void showEnvironmental() {
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container,
                response != null ? ResultDataMapper.environmentalDetails(response) : MockDataProvider.getEnvironmentalDetails(),
                true);
    }

    private void showRegulatorySummary() {
        container.removeAllViews();
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container,
                response != null ? ResultDataMapper.landUseZoning(response) : MockDataProvider.getLandUseZoning(),
                true);
        addViewFullButton("View Full Regulatory Information", RegulatoryInfoActivity.class);
    }

    private void showBuildingRulesSummary() {
        container.removeAllViews();
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container,
                response != null ? ResultDataMapper.farFsi(response) : MockDataProvider.getFarFsi(),
                true);
        addViewFullButton("View Full Building Rules", BuildingRulesActivity.class);
    }

    private void addViewFullButton(String text, Class<?> target) {
        MaterialButton button = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        button.setText(text);
        button.setTextColor(getResources().getColor(R.color.blue));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(32, 16, 32, 24);
        button.setLayoutParams(params);
        button.setOnClickListener(v -> startActivity(new Intent(this, target)));
        container.addView(button);
    }
}
