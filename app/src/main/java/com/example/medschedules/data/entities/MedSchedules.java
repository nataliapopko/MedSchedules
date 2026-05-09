package com.example.medschedules.data.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "MedSchedules",
        foreignKeys = @ForeignKey(entity = Meds.class,
                parentColumns = "id",
                childColumns = "med_id",
                onDelete = ForeignKey.CASCADE)) // Видаляється разом з курсом[cite: 1]
public class MedSchedules {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int med_id;
    public String scheduled_time; // напр. "08:00"[cite: 1]
    public double dosage;
    public String userId = "local_user";
    public long lastUpdated = System.currentTimeMillis();
    public boolean isSynced = false;
}
