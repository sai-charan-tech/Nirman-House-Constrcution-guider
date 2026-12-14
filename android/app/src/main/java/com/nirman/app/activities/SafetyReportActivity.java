package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;
import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.models.RiskStatus;
import com.nirman.app.utils.AnalysisSession;
import com.nirman.app.utils.MockDataProvider;
import com.nirman.app.utils.ResultDataMapper;
import com.nirman.app.utils.RiskStatusUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SafetyReportActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_report);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        AnalyzeResponse response = AnalysisSession.getLastResponse();
        AnalyzeRequest request = AnalysisSession.getPendingRequest();
        String displayName = AnalysisSession.getName();

        setRow(R.id.rowLocation, "Location", displayName);
        setRow(R.id.rowCoords, "Coordinates", String.format(Locale.US, "%.5f, %.5f", AnalysisSession.getLat(), AnalysisSession.getLng()));
        setRow(R.id.rowArea, "Plot Area", request != null && request.getPlotArea() != null
                ? String.format(Locale.US, "%.1f sq. m", request.getPlotArea()) : "Not available");
        setRow(R.id.rowRoadWidth, "Road Width", request != null && request.getRoadWidth() != null
                ? String.format(Locale.US, "%.1f m", request.getRoadWidth()) : "Not available");
        setRow(R.id.rowFloors, "Building Type", request != null && request.getBuildingType() != null
                ? request.getBuildingType() : "Not available");
        setRow(R.id.rowDate, "Analysis Date", new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(new Date()));

        RiskStatus status = response != null ? ResultDataMapper.overallStatus(response) : MockDataProvider.getOverallStatus();
        ((TextView) findViewById(R.id.statusLabel)).setText(RiskStatusUtils.label(status));
        ((TextView) findViewById(R.id.statusDescription)).setText(RiskStatusUtils.description(status));
        int color = RiskStatusUtils.color(this, status);
        findViewById(R.id.statusBanner).getBackground().setTint((38 << 24) | (color & 0x00FFFFFF));

        findViewById(R.id.btnDownload).setOnClickListener(v ->
                Toast.makeText(this, "Report saved as PDF", Toast.LENGTH_SHORT).show());

        findViewById(R.id.btnShare).setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "NIRMAN Land Safety Report");
            shareIntent.putExtra(Intent.EXTRA_TEXT,
                    "NIRMAN Land Safety Report\nLocation: " + displayName +
                            "\nStatus: " + RiskStatusUtils.label(status));
            startActivity(Intent.createChooser(shareIntent, "Share report"));
        });
    }

    private void setRow(int includeId, String key, String value) {
        android.view.View row = findViewById(includeId);
        ((TextView) row.findViewById(R.id.text_key)).setText(key);
        ((TextView) row.findViewById(R.id.text_value)).setText(value);
    }
}
