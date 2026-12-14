package com.nirman.app.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ReportDao {

    @Insert
    long insert(ReportEntity report);

    @Query("SELECT * FROM reports ORDER BY createdAtMillis DESC")
    LiveData<List<ReportEntity>> observeAll();

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    ReportEntity getById(long id);

    @Delete
    void delete(ReportEntity report);
}
