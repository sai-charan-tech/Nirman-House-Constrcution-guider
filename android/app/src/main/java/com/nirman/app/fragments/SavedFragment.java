package com.nirman.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nirman.app.R;
import com.nirman.app.activities.PlotDetailsActivity;
import com.nirman.app.adapters.SavedAdapter;
import com.nirman.app.db.SavedLocationEntity;
import com.nirman.app.utils.Constants;
import com.nirman.app.viewmodel.SavedViewModel;

import java.util.ArrayList;
import java.util.List;

public class SavedFragment extends Fragment {

    private SavedViewModel viewModel;
    private SavedAdapter adapter;
    private final List<SavedLocationEntity> locations = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_saved, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(SavedViewModel.class);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_saved);
        View emptyGroup = view.findViewById(R.id.group_empty);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new SavedAdapter(locations, new SavedAdapter.OnSavedActionListener() {
            @Override
            public void onOpen(SavedLocationEntity location) {
                Intent intent = new Intent(requireContext(), PlotDetailsActivity.class);
                intent.putExtra(Constants.EXTRA_LATITUDE, location.latitude);
                intent.putExtra(Constants.EXTRA_LONGITUDE, location.longitude);
                intent.putExtra(Constants.EXTRA_ADDRESS, location.address);
                startActivity(intent);
            }

            @Override
            public void onRemove(SavedLocationEntity location) {
                viewModel.delete(location);
                Toast.makeText(requireContext(), "Removed from saved locations", Toast.LENGTH_SHORT).show();
            }
        });
        recyclerView.setAdapter(adapter);

        viewModel.getSavedLocations().observe(getViewLifecycleOwner(), list -> {
            locations.clear();
            if (list != null) locations.addAll(list);
            adapter.notifyDataSetChanged();
            emptyGroup.setVisibility(locations.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}
