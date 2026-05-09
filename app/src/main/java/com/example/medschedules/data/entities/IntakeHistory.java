package com.example.medschedules.data.entities;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

@Entity(tableName = "IntakeHistory",
        indices = {@androidx.room.Index("scheduled_date")},
        foreignKeys = @ForeignKey(entity = Meds.class,
                parentColumns = "id",
                childColumns = "med_id",
                onDelete = ForeignKey.CASCADE))
public class IntakeHistory {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int med_id;
    public long scheduled_date; // напр. 2026-05-03[cite: 1]
    public String scheduled_time;
    public String status; // EXPECTED, TAKEN, MISSED[cite: 1]
    public String actual_intake_time;
    public double actual_dosage;

    public String userId = "local_user";
    public long lastUpdated = System.currentTimeMillis();
    public boolean isSynced = false;
}
