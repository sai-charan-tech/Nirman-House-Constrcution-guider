package com.nirman.app.activities;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayout;
import com.nirman.app.R;
import com.nirman.app.utils.MockDataProvider;
import com.nirman.app.utils.ViewUtils;

public class RegulatoryInfoActivity extends AppCompatActivity {

    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tabbed_keyvalue);

        ((TextView) findViewById(R.id.screenTitle)).setText(R.string.regulatory_information);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        container = findViewById(R.id.contentContainer);
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.addTab(tabs.newTab().setText("Land Use / Zoning"));
        tabs.addTab(tabs.newTab().setText("Government Rules"));

        showLandUse();

        findViewById(R.id.infoNote).setVisibility(android.view.View.VISIBLE);
        ((TextView) findViewById(R.id.infoNoteText)).setText("Check latest regulations before construction.");

        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 1) showGovernmentRules();
                else showLandUse();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void showLandUse() {
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container, MockDataProvider.getLandUseZoning(), true);
    }

    private void showGovernmentRules() {
        ViewUtils.populateKeyValueRows(getLayoutInflater(), container, MockDataProvider.getGovernmentRules(), true);
    }
}