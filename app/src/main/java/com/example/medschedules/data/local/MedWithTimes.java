package com.example.medschedules.data.local;

import androidx.room.Embedded;
import androidx.room.Relation;

import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.entities.Meds;

import java.util.List;

public class MedWithTimes {
    @Embedded
    public Meds med; // Основна сутність ліків

    @Relation(
            parentColumn = "id", // ID з таблиці Meds
            entityColumn = "med_id" // Зовнішній ключ у таблиці розкладу годин
    )
    public List<MedSchedules> schedules; // Список усіх годин для цих ліків
}