package com.example.medschedules.data.entities;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "Meds")
public class Meds {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String userId = "local_user";
    public long lastUpdated = System.currentTimeMillis();
    public boolean isSynced = false;

    public String name;
    public String unit; // табл., мл, мг тощо
    public String frequency_type; // DAILY, DAYS_OF_WEEK, CYCLIC
    public String days_of_week; // для DAYS_OF_WEEK
    public Integer cycle_on_days; // для CYCLIC
    public Integer cycle_off_days;
    public long start_date;
    public Long end_date; // Може бути null (постійно)
    public String description;
    @ColumnInfo(name = "is_active", defaultValue = "1")
    public int isActive = 1;
}
