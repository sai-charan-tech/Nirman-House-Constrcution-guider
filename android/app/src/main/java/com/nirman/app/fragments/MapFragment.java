package com.nirman.app.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import com.nirman.app.R;
import com.nirman.app.activities.PlotDetailsActivity;
import com.nirman.app.utils.Constants;
import com.nirman.app.utils.FormatUtils;
import com.nirman.app.utils.MapTileSources;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Map screen - now backed by osmdroid (OpenStreetMap tiles) instead of the Google Maps SDK.
 *
 * Why: the Google Maps SDK needs a Cloud-billed API key + SHA-1 registration before a single
 * tile will render, which is exactly what was blocking this screen. The Flutter sibling app
 * never had that problem because it uses flutter_map + OpenStreetMap, which needs none of
 * that. This screen now uses the same free approach, so it works the same way out of the box.
 */
public class MapFragment extends Fragment {

    private MapView mapView;
    private FusedLocationProviderClient fusedLocationClient;
    private MyLocationNewOverlay myLocationOverlay;
    private Marker selectedMarker;

    private View groupHint;
    private View groupSelected;
    private TextView textCoordinates;
    private TextView textAddress;
    private EditText editSearch;

    private double selectedLat = Constants.DEFAULT_LAT;
    private double selectedLng = Constants.DEFAULT_LNG;
    private String selectedAddress = "";
    private boolean hasSelection = false;

    private int mapTypeIndex = 0;
    private int rotationIndex = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        groupHint = view.findViewById(R.id.group_hint);
        groupSelected = view.findViewById(R.id.group_selected);
        textCoordinates = view.findViewById(R.id.text_coordinates);
        textAddress = view.findViewById(R.id.text_address);
        editSearch = view.findViewById(R.id.edit_search);

        MaterialButton continueButton = view.findViewById(R.id.button_continue);
        continueButton.setOnClickListener(v -> goToPlotDetails());

        view.findViewById(R.id.fab_my_location).setOnClickListener(v -> useCurrentLocation());
        view.findViewById(R.id.fab_zoom_in).setOnClickListener(v -> {
            if (mapView != null) mapView.getController().zoomIn();
        });
        view.findViewById(R.id.fab_zoom_out).setOnClickListener(v -> {
            if (mapView != null) mapView.getController().zoomOut();
        });
        view.findViewById(R.id.fab_map_type).setOnClickListener(v -> cycleMapType());
        view.findViewById(R.id.fab_3d).setOnClickListener(v -> rotateView());

        editSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                searchLocation(editSearch.getText().toString());
                return true;
            }
            return false;
        });

        mapView = view.findViewById(R.id.map_container);
        setUpMap();
    }

    private void setUpMap() {
        mapView.setTileSource(MapTileSources.STANDARD);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);
        mapView.getController().setZoom(12.0);
        mapView.getController().setCenter(new GeoPoint(Constants.DEFAULT_LAT, Constants.DEFAULT_LNG));

        // Tap-to-select, replacing GoogleMap.setOnMapClickListener.
        mapView.getOverlays().add(new Overlay() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e, MapView mapView) {
                GeoPoint point = (GeoPoint) mapView.getProjection().fromPixels((int) e.getX(), (int) e.getY());
                selectLocation(point.getLatitude(), point.getLongitude());
                return true;
            }
        });

        try {
            boolean granted = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), mapView);
                myLocationOverlay.enableMyLocation();
                mapView.getOverlays().add(myLocationOverlay);
            }
        } catch (SecurityException ignored) {
            // Permission not granted yet; user can still tap the map to select a location.
        }
    }

    /** Cycles Standard -> Satellite -> Terrain, using real free tile sources (see MapTileSources). */
    private void cycleMapType() {
        if (mapView == null) return;
        mapTypeIndex = (mapTypeIndex + 1) % MapTileSources.CYCLE.length;
        mapView.setTileSource(MapTileSources.CYCLE[mapTypeIndex]);
        mapView.invalidate();
    }

    /**
     * osmdroid has no camera tilt, so this rotates the map instead of faking a 3D tilt -
     * genuine, if more modest, functionality rather than a fabricated effect.
     */
    private void rotateView() {
        if (mapView == null) return;
        rotationIndex = (rotationIndex + 1) % 4;
        mapView.setMapOrientation(rotationIndex * 90f);
    }

    private void selectLocation(double lat, double lng) {
        selectedLat = lat;
        selectedLng = lng;
        hasSelection = true;

        if (mapView != null) {
            if (selectedMarker != null) {
                mapView.getOverlays().remove(selectedMarker);
            }
            selectedMarker = new Marker(mapView);
            selectedMarker.setPosition(new GeoPoint(lat, lng));
            selectedMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            mapView.getOverlays().add(selectedMarker);
            mapView.getController().animateTo(new GeoPoint(lat, lng));
            mapView.invalidate();
        }

        textCoordinates.setText(FormatUtils.coordinate(lat, lng));
        selectedAddress = "";
        textAddress.setText(getString(R.string.not_available));
        groupHint.setVisibility(View.GONE);
        groupSelected.setVisibility(View.VISIBLE);

        resolveAddress(lat, lng);
    }

    private void resolveAddress(double lat, double lng) {
        if (!Geocoder.isPresent()) return;
        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
            @SuppressWarnings("deprecation")
            List<Address> results = geocoder.getFromLocation(lat, lng, 1);
            if (results != null && !results.isEmpty()) {
                Address address = results.get(0);
                StringBuilder sb = new StringBuilder();
                if (address.getSubLocality() != null) sb.append(address.getSubLocality()).append(", ");
                if (address.getLocality() != null) sb.append(address.getLocality()).append(", ");
                if (address.getAdminArea() != null) sb.append(address.getAdminArea());
                selectedAddress = sb.toString().replaceAll(", $", "");
                if (isAdded()) textAddress.setText(selectedAddress);
            }
        } catch (IOException e) {
            // Reverse geocoding is best-effort; coordinates remain accurate and usable without an address.
        }
    }

    private void searchLocation(String query) {
        if (TextUtils.isEmpty(query) || !Geocoder.isPresent()) return;
        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
            @SuppressWarnings("deprecation")
            List<Address> results = geocoder.getFromLocationName(query, 1);
            if (results != null && !results.isEmpty()) {
                Address address = results.get(0);
                selectLocation(address.getLatitude(), address.getLongitude());
            } else {
                Toast.makeText(requireContext(), "Location not found", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(requireContext(), R.string.no_internet, Toast.LENGTH_SHORT).show();
        }
    }

    private void useCurrentLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    Constants.LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                selectLocation(location.getLatitude(), location.getLongitude());
                if (mapView != null) {
                    mapView.getController().animateTo(new GeoPoint(location.getLatitude(), location.getLongitude()));
                    mapView.getController().setZoom(15.0);
                }
            } else {
                Toast.makeText(requireContext(), "Current location unavailable right now", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == Constants.LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (mapView != null && myLocationOverlay == null) {
                    try {
                        myLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), mapView);
                        myLocationOverlay.enableMyLocation();
                        mapView.getOverlays().add(myLocationOverlay);
                    } catch (SecurityException ignored) {
                        // Should not happen - permission was just granted.
                    }
                }
                useCurrentLocation();
            } else {
                Toast.makeText(requireContext(), R.string.location_permission_denied, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }

    private void goToPlotDetails() {
        if (!hasSelection) {
            Toast.makeText(requireContext(), R.string.tap_to_select, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(requireContext(), PlotDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_LATITUDE, selectedLat);
        intent.putExtra(Constants.EXTRA_LONGITUDE, selectedLng);
        intent.putExtra(Constants.EXTRA_ADDRESS, selectedAddress);
        startActivity(intent);
    }
}
