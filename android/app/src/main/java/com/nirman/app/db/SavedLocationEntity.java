package com.nirman.app.db;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** A location the user bookmarked from the Map or Result screen, for the Saved tab. */
@Entity(tableName = "saved_locations")
public class SavedLocationEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public double latitude;
    public double longitude;
    public String address;
    public String note;
    public long savedAtMillis;
}
