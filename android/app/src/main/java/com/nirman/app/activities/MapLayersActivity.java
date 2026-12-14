package com.nirman.app.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;
import com.nirman.app.utils.Constants;
import com.nirman.app.utils.FormatUtils;
import com.nirman.app.utils.MapTileSources;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.List;

public class MapLayersActivity extends AppCompatActivity {

    public static final String EXTRA_LEGEND = "extra_legend";

    private double latitude;
    private double longitude;
    private String address;
    private List<String> legend;
    private MapView mapView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map_layers);

        latitude = getIntent().getDoubleExtra(Constants.EXTRA_LATITUDE, Constants.DEFAULT_LAT);
        longitude = getIntent().getDoubleExtra(Constants.EXTRA_LONGITUDE, Constants.DEFAULT_LNG);
        address = getIntent().getStringExtra(Constants.EXTRA_ADDRESS);
        legend = getIntent().getStringArrayListExtra(EXTRA_LEGEND);

        findViewById(R.id.button_back).setOnClickListener(v -> finish());

        mapView = findViewById(R.id.map_container);
        setUpMap();

        buildLegend();
    }

    private void setUpMap() {
        mapView.setTileSource(MapTileSources.STANDARD);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);

        GeoPoint position = new GeoPoint(latitude, longitude);
        mapView.getController().setZoom(16.0);
        mapView.getController().setCenter(position);

        Marker marker = new Marker(mapView);
        marker.setPosition(position);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle(FormatUtils.coordinate(latitude, longitude));
        marker.setSnippet(address);
        mapView.getOverlays().add(marker);
        mapView.invalidate();

        // Only the plot marker itself is drawn from real, known coordinates. Water/drainage/FTL
        // geometries live in the backend's spatial_features table and are not exposed by
        // /api/nirman/analyze as shapes - only as nearest-feature names/distances - so no
        // fabricated polygons or circles are drawn here; see the legend list for what was found.
    }

    private void buildLegend() {
        LinearLayout container = findViewById(R.id.legend_container);

        addLegendRow(container, "Selected plot", R.color.status_green);

        if (legend != null && !legend.isEmpty()) {
            for (String entry : legend) {
                addLegendRow(container, entry, R.color.status_grey);
            }
        } else {
            View emptyRow = LayoutInflater.from(this).inflate(R.layout.item_legend_row, container, false);
            ((TextView) emptyRow.findViewById(R.id.text_legend_label))
                    .setText("No additional GIS layers returned by the backend for this point.");
            emptyRow.findViewById(R.id.dot).setVisibility(View.INVISIBLE);
            container.addView(emptyRow);
        }
    }

    private void addLegendRow(LinearLayout container, String label, int colorRes) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_legend_row, container, false);
        row.findViewById(R.id.dot).setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(ContextCompat.getColor(this, colorRes)));
        ((TextView) row.findViewById(R.id.text_legend_label)).setText(label);
        container.addView(row);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }
}
