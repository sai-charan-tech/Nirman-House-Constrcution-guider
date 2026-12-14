package com.nirman.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.nirman.app.db.ReportEntity;
import com.nirman.app.repository.NirmanRepository;

import java.util.List;

public class ReportsViewModel extends AndroidViewModel {

    private final NirmanRepository repository;
    private final LiveData<List<ReportEntity>> reports;

    public ReportsViewModel(@NonNull Application application) {
        super(application);
        repository = NirmanRepository.getInstance(application);
        reports = repository.observeReports();
    }

    public LiveData<List<ReportEntity>> getReports() {
        return reports;
    }

    public void delete(ReportEntity report) {
        repository.deleteReport(report);
    }
}
