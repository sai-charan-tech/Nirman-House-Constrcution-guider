package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;
import com.nirman.app.views.PlotOverlayView;

public class DrawAreaActivity extends AppCompatActivity {

    private PlotOverlayView overlay;
    private TextView tvArea;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_draw_area);

        overlay = findViewById(R.id.plotOverlay);
        overlay.setEditable(true);
        tvArea = findViewById(R.id.tvArea);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnUndo).setOnClickListener(v -> {
            overlay.undoLastPoint();
            updateArea();
        });

        findViewById(R.id.btnClear).setOnClickListener(v -> {
            overlay.clearPoints();
            updateArea();
        });

        findViewById(R.id.btnFinish).setOnClickListener(v -> {
            if (overlay.getPointCount() < 3) {
                Toast.makeText(this, "Add at least 3 points to form a plot", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Plot boundary finished", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnConfirm).setOnClickListener(v -> {
            startActivity(new Intent(this, SelectLandActivity.class));
            finish();
        });
    }

    private void updateArea() {
        int points = overlay.getPointCount();
        if (points < 3) {
            tvArea.setText("--");
        } else {
            tvArea.setText("2,000 sq. yards");
        }
    }
}