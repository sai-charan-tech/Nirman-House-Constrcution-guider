package com.nirman.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.nirman.app.models.AnalyzeRequest;
import com.nirman.app.models.AnalyzeResponse;
import com.nirman.app.repository.ApiCallback;
import com.nirman.app.repository.NirmanRepository;

public class AnalyzeViewModel extends AndroidViewModel {

    private final NirmanRepository repository;
    public final MutableLiveData<AnalyzeResponse> result = new MutableLiveData<>();
    public final MutableLiveData<String> error = new MutableLiveData<>();

    public AnalyzeViewModel(@NonNull Application application) {
        super(application);
        repository = NirmanRepository.getInstance(application);
    }

    public void analyze(AnalyzeRequest request) {
        repository.analyze(request, new ApiCallback<AnalyzeResponse>() {
            @Override
            public void onSuccess(AnalyzeResponse response) {
                result.postValue(response);
            }

            @Override
            public void onError(String userMessage) {
                error.postValue(userMessage);
            }
        });
    }
}