package com.nirman.app.diagnostics;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;
import com.nirman.app.utils.MapTileSources;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

/**
 * MapDiagnosticActivity
 * ----------------------------------------------------------------------------------------
 * Deliberately isolated from every other part of NIRMAN: no GIS overlays, no Retrofit, no
 * Room, no HYDRA/FTL/flood layers, no custom UI. Its ONLY job is to answer one question:
 *
 *      "Do real OpenStreetMap tiles actually render in this app, on this build?"
 *
 * Unlike the old Google-Maps-SDK version of this screen, there is no Cloud key/billing/SHA-1
 * step to get wrong - if this screen shows a grey/blank map, the most likely cause is simply
 * no internet connectivity (tiles are fetched live from the OpenStreetMap tile servers), not
 * an app-configuration problem.
 *
 * Launch it manually during development with:
 *   adb shell am start -n com.nirman.app/.diagnostics.MapDiagnosticActivity
 */
public class MapDiagnosticActivity extends AppCompatActivity {

    private static final String TAG = "NIRMAN_MapDiagnostic";
    private static final GeoPoint HYDERABAD = new GeoPoint(17.3850, 78.4867);
    private static final double DEFAULT_ZOOM = 12.0;

    private TextView statusText;
    private MapView mapView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate: starting isolated Maps diagnostic screen");
        setContentView(R.layout.activity_map_diagnostic);

        statusText = findViewById(R.id.text_diagnostic_status);
        setStatus("Loading OpenStreetMap tiles (osmdroid) - no API key required...");

        mapView = findViewById(R.id.map_diagnostic_container);
        mapView.setTileSource(MapTileSources.STANDARD);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(DEFAULT_ZOOM);
        mapView.getController().setCenter(HYDERABAD);

        Marker marker = new Marker(mapView);
        marker.setPosition(HYDERABAD);
        marker.setTitle("Hyderabad");
        mapView.getOverlays().add(marker);
        mapView.invalidate();

        setStatus("Map initialized and centered on Hyderabad. If you see street tiles below, "
                + "osmdroid is working correctly. If tiles stay grey, check your internet "
                + "connection - that's the only external dependency this screen has.");
        Log.d(TAG, "Map configured, marker added, centered on Hyderabad.");
    }

    private void setStatus(String message) {
        if (statusText != null) {
            statusText.setText(message);
        }
        Log.d(TAG, "STATUS: " + message);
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
