package com.nirman.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.nirman.app.R;
import com.nirman.app.activities.ResultActivity;
import com.nirman.app.adapters.ReportsAdapter;
import com.nirman.app.db.ReportEntity;
import com.nirman.app.utils.Constants;
import com.nirman.app.viewmodel.ReportsViewModel;

import java.util.ArrayList;
import java.util.List;

public class ReportsFragment extends Fragment {

    private ReportsViewModel viewModel;
    private ReportsAdapter adapter;
    private final List<ReportEntity> reports = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reports, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(ReportsViewModel.class);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_reports);
        View emptyGroup = view.findViewById(R.id.group_empty);
        SwipeRefreshLayout swipeRefresh = view.findViewById(R.id.swipe_refresh);

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ReportsAdapter(reports, report -> {
            Intent intent = new Intent(requireContext(), ResultActivity.class);
            intent.putExtra(Constants.EXTRA_REPORT_ID, report.id);
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(() -> swipeRefresh.setRefreshing(false));

        viewModel.getReports().observe(getViewLifecycleOwner(), list -> {
            reports.clear();
            if (list != null) reports.addAll(list);
            adapter.notifyDataSetChanged();
            emptyGroup.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}
