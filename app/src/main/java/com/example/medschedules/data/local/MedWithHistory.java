package com.example.medschedules.data.local;

import androidx.room.ColumnInfo;
import androidx.room.Embedded;

import com.example.medschedules.data.entities.IntakeHistory;

public class MedWithHistory {
    @Embedded
    public IntakeHistory history;

    @ColumnInfo(name = "name")
    public String medName;

    @ColumnInfo(name = "dosage")
    public double dosage; // Беремо double з MedSchedules

    @ColumnInfo(name = "unit")
    public String unit; // Беремо з Meds
}