package com.nirman.app.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface SavedLocationDao {

    @Insert
    long insert(SavedLocationEntity location);

    @Query("SELECT * FROM saved_locations ORDER BY savedAtMillis DESC")
    LiveData<List<SavedLocationEntity>> observeAll();

    @Delete
    void delete(SavedLocationEntity location);
}
