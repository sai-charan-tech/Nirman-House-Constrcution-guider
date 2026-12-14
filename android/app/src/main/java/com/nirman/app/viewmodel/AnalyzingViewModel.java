package com.nirman.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.repository.ApiCallback;
import com.nirman.app.repository.NirmanRepository;

public class AnalyzingViewModel extends AndroidViewModel {

    private final NirmanRepository repository;
    private final MutableLiveData<AnalyzeResponse> result = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public AnalyzingViewModel(@NonNull Application application) {
        super(application);
        repository = NirmanRepository.getInstance(application);
    }

    public LiveData<AnalyzeResponse> getResult() {
        return result;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void runAnalysis(AnalyzeRequest request) {
        repository.analyze(request, new ApiCallback<AnalyzeResponse>() {
            @Override
            public void onSuccess(AnalyzeResponse response) {
                result.postValue(response);
            }

            @Override
            public void onError(String message) {
                error.postValue(message);
            }
        });
    }
}