package com.nirman.app.activities;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;

public class ThreeDViewActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_3d_view);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        setupToggle(R.id.toggle360, R.drawable.ic_360, "360° View");
        setupToggle(R.id.toggleStreet, R.drawable.ic_street_view, "Street View");
        setupToggle(R.id.togglePhotos, R.drawable.ic_photo, "Photos");

        findViewById(R.id.btnPrev).setOnClickListener(v ->
                Toast.makeText(this, "Previous view", Toast.LENGTH_SHORT).show());
        findViewById(R.id.btnNext).setOnClickListener(v ->
                Toast.makeText(this, "Next view", Toast.LENGTH_SHORT).show());
    }

    private void setupToggle(int includeId, int icon, String label) {
        android.view.View row = findViewById(includeId);
        ((ImageView) row.findViewById(R.id.toggleIcon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.toggleLabel)).setText(label);
        row.setOnClickListener(v -> Toast.makeText(this, label + " selected", Toast.LENGTH_SHORT).show());
    }
}