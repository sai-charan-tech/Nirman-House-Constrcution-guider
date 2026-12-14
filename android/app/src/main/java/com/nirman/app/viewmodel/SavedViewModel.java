package com.nirman.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.nirman.app.db.SavedLocationEntity;
import com.nirman.app.repository.NirmanRepository;

import java.util.List;

public class SavedViewModel extends AndroidViewModel {

    private final NirmanRepository repository;
    private final LiveData<List<SavedLocationEntity>> savedLocations;

    public SavedViewModel(@NonNull Application application) {
        super(application);
        repository = NirmanRepository.getInstance(application);
        savedLocations = repository.observeSavedLocations();
    }

    public LiveData<List<SavedLocationEntity>> getSavedLocations() {
        return savedLocations;
    }

    public void save(SavedLocationEntity location) {
        repository.saveLocation(location);
    }

    public void delete(SavedLocationEntity location) {
        repository.deleteSavedLocation(location);
    }
}
