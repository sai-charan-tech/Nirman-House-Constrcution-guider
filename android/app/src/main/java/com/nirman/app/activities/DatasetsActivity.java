package com.nirman.app.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nirman.app.R;
import com.nirman.app.adapters.DatasetAdapter;
import com.nirman.app.utils.MockDataProvider;

public class DatasetsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_datasets);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerDatasets);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(new DatasetAdapter(MockDataProvider.getDatasets()));
    }
}