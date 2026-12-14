package com.nirman.app.activities;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayout;
import com.nirman.app.R;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.utils.AnalysisSession;
import com.nirman.app.utils.MockDataProvider;
import com.nirman.app.utils.ResultDataMapper;
import com.nirman.app.utils.ViewUtils;

public class BuildingRulesActivity extends AppCompatActivity {

    private LinearLayout container;
    private AnalyzeResponse response;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tabbed_keyvalue);

        response = AnalysisSession.getLastResponse();

        ((TextView) findViewById(R.id.screenTitle)).setText(R.string.building_rules_limits);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        container = findViewById(R.id.contentContainer);
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.addTab(tabs.newTab().setText("Setbacks & Margins"));
        tabs.addTab(tabs.newTab().setText("FAR / FSI"));
        tabs.addTab(tabs.newTab().setText("Height Limits"));

        showSetbacks();

        findViewById(R.id.infoNote).setVisibility(android.view.View.VISIBLE);
        ((TextView) findViewById(R.id.infoNoteText)).setText(
                "These are general rules. Please verify with the latest HMDA/GHMC regulations and a qualified professional.");

        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 1: showFarFsi(); break;
                    case 2: showHeightLimits(); break;
                    default: showSetbacks();
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void showSetbacks() {
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container,
                response != null ? ResultDataMapper.setbacksMargins(response) : MockDataProvider.getSetbacksMargins(),
                true);
    }

    private void showFarFsi() {
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container,
                response != null ? ResultDataMapper.farFsi(response) : MockDataProvider.getFarFsi(),
                true);
    }

    private void showHeightLimits() {
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container,
                response != null ? ResultDataMapper.heightLimits(response) : MockDataProvider.getHeightLimits(),
                true);
    }
}
