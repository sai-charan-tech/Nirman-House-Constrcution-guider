package com.nirman.app.activities;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.nirman.app.R;
import com.nirman.app.models.LegendItem;
import com.nirman.app.utils.MockDataProvider;

public class MapActiveLayersActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_active_layers);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        LinearLayout legendContainer = findViewById(R.id.legendContainer);
        for (LegendItem item : MockDataProvider.getFloodLegend()) {
            View row = getLayoutInflater().inflate(R.layout.item_legend_row, legendContainer, false);
            View dot = row.findViewById(R.id.dot);
            GradientDrawable bg = (GradientDrawable) dot.getBackground().mutate();
            bg.setColor(ContextCompat.getColor(this, item.colorRes));
            ((TextView) row.findViewById(R.id.text_legend_label)).setText(item.label);
            legendContainer.addView(row);
        }
    }
}