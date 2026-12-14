package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;
import com.nirman.app.utils.AnalysisSession;
import com.nirman.app.utils.MapTileSources;
import com.nirman.app.views.PlotOverlayView;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.Locale;

/**
 * Shows the REAL point the user picked on MapFragment (from AnalysisSession) on a real
 * OpenStreetMap view with a marker, instead of the previous hardcoded Gachibowli mock data.
 */
public class SelectLandActivity extends AppCompatActivity {

    private MapView mapView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_select_land);

        double lat = AnalysisSession.getLat();
        double lng = AnalysisSession.getLng();
        String name = AnalysisSession.getName();

        mapView = findViewById(R.id.mapView);
        mapView.setTileSource(MapTileSources.STANDARD);
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(17.0);
        GeoPoint point = new GeoPoint(lat, lng);
        mapView.getController().setCenter(point);

        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setTitle(name);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        mapView.getOverlays().add(marker);
        mapView.invalidate();

        String latLngText = String.format(Locale.US, "Lat: %.5f   Lng: %.5f", lat, lng);

        ((TextView) findViewById(R.id.tagLocationName)).setText(name);
        ((TextView) findViewById(R.id.tagLatLng)).setText(latLngText);
        ((TextView) findViewById(R.id.tagArea)).setText("Tap \"Edit Area\" to mark the plot boundary");
        ((TextView) findViewById(R.id.bottomLocationLine)).setText(name + " · " + latLngText);

        PlotOverlayView overlay = findViewById(R.id.plotOverlay);
        overlay.setEditable(false);
        overlay.resetDefaultShape();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btn3d).setOnClickListener(v ->
                startActivity(new Intent(this, ThreeDViewActivity.class)));

        findViewById(R.id.btnEditArea).setOnClickListener(v ->
                startActivity(new Intent(this, DrawAreaActivity.class)));

        findViewById(R.id.btnProceed).setOnClickListener(v ->
                startActivity(new Intent(this, PlotDetailsActivity.class)));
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
