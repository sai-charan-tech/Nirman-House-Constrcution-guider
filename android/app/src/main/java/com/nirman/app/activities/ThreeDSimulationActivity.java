package com.nirman.app.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayout;
import com.nirman.app.R;

public class ThreeDSimulationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_3d_simulation);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        setRow(R.id.rowHeight, "Height", "~10.5 m");
        setRow(R.id.rowFloors, "Floors", "3");
        setRow(R.id.rowSetbacks, "Setbacks", "As per applicable rule data");

        TabLayout tabs = findViewById(R.id.tabs);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                Toast.makeText(ThreeDSimulationActivity.this,
                        tab.getPosition() == 0 ? "Showing proposed building" : "Showing surroundings",
                        Toast.LENGTH_SHORT).show();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setRow(int includeId, String key, String value) {
        android.view.View row = findViewById(includeId);
        ((TextView) row.findViewById(R.id.text_key)).setText(key);
        ((TextView) row.findViewById(R.id.text_value)).setText(value);
    }
}