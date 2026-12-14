package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.nirman.app.R;
import com.nirman.app.utils.Constants;
import com.nirman.app.utils.FormatUtils;
import com.nirman.app.utils.ValidationUtils;

public class PlotDetailsActivity extends AppCompatActivity {

    private double latitude;
    private double longitude;
    private String address;

    private EditText editPlotArea;
    private EditText editRoadWidth;
    private EditText editFloors;
    private Spinner spinnerPlotUnit;
    private Spinner spinnerRoadWidthUnit;
    private Spinner spinnerBuildingType;
    private Spinner spinnerConstructionType;
    private Spinner spinnerPurpose;
    private RadioGroup radioBasement;
    private RadioGroup radioExistingStructure;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plot_details);

        latitude = getIntent().getDoubleExtra(Constants.EXTRA_LATITUDE, Constants.DEFAULT_LAT);
        longitude = getIntent().getDoubleExtra(Constants.EXTRA_LONGITUDE, Constants.DEFAULT_LNG);
        address = getIntent().getStringExtra(Constants.EXTRA_ADDRESS);

        TextView textCoordinates = findViewById(R.id.text_coordinates);
        TextView textAddress = findViewById(R.id.text_address);
        textCoordinates.setText(FormatUtils.coordinate(latitude, longitude));
        textAddress.setText(FormatUtils.orDash(address));

        findViewById(R.id.button_back).setOnClickListener(v -> finish());
        findViewById(R.id.button_edit_location).setOnClickListener(v -> finish());

        editPlotArea = findViewById(R.id.edit_plot_area);
        editRoadWidth = findViewById(R.id.edit_road_width);
        editFloors = findViewById(R.id.edit_floors);
        spinnerPlotUnit = findViewById(R.id.spinner_plot_unit);
        spinnerRoadWidthUnit = findViewById(R.id.spinner_road_width_unit);
        spinnerBuildingType = findViewById(R.id.spinner_building_type);
        spinnerConstructionType = findViewById(R.id.spinner_construction_type);
        spinnerPurpose = findViewById(R.id.spinner_purpose);
        radioBasement = findViewById(R.id.radio_basement);
        radioExistingStructure = findViewById(R.id.radio_existing_structure);

        MaterialButton submitButton = findViewById(R.id.button_submit);
        submitButton.setOnClickListener(v -> onSubmit());
    }

    private void onSubmit() {
        String plotAreaText = editPlotArea.getText().toString();
        String roadWidthText = editRoadWidth.getText().toString();
        String floorsText = editFloors.getText().toString();

        if (!ValidationUtils.isPositiveNumber(plotAreaText)) {
            editPlotArea.setError(getString(R.string.error_plot_area_required));
            editPlotArea.requestFocus();
            return;
        }
        if (!ValidationUtils.isPositiveNumber(roadWidthText)) {
            editRoadWidth.setError(getString(R.string.error_road_width_required));
            editRoadWidth.requestFocus();
            return;
        }
        if (!ValidationUtils.isPositiveInteger(floorsText)) {
            editFloors.setError(getString(R.string.error_floors_required));
            editFloors.requestFocus();
            return;
        }

        boolean basement = radioBasement.getCheckedRadioButtonId() == R.id.radio_basement_yes;
        boolean existingStructure = radioExistingStructure.getCheckedRadioButtonId() == R.id.radio_existing_yes;

        Intent intent = new Intent(this, AnalyzingActivity.class);
        intent.putExtra(Constants.EXTRA_LATITUDE, latitude);
        intent.putExtra(Constants.EXTRA_LONGITUDE, longitude);
        intent.putExtra(Constants.EXTRA_ADDRESS, address);
        intent.putExtra(Constants.EXTRA_PLOT_AREA, ValidationUtils.toDoubleOrZero(plotAreaText));
        intent.putExtra(Constants.EXTRA_PLOT_UNIT, spinnerPlotUnit.getSelectedItem().toString());
        intent.putExtra(Constants.EXTRA_ROAD_WIDTH, ValidationUtils.toDoubleOrZero(roadWidthText));
        intent.putExtra(Constants.EXTRA_ROAD_WIDTH_UNIT, spinnerRoadWidthUnit.getSelectedItem().toString());
        intent.putExtra(Constants.EXTRA_FLOORS, Integer.parseInt(floorsText.trim()));
        intent.putExtra(Constants.EXTRA_BUILDING_TYPE, spinnerBuildingType.getSelectedItem().toString());
        intent.putExtra(Constants.EXTRA_CONSTRUCTION_TYPE, spinnerConstructionType.getSelectedItem().toString());
        intent.putExtra(Constants.EXTRA_PURPOSE, spinnerPurpose.getSelectedItem().toString());
        intent.putExtra(Constants.EXTRA_BASEMENT, basement);
        intent.putExtra(Constants.EXTRA_EXISTING_STRUCTURE, existingStructure);
        startActivity(intent);
    }
}
