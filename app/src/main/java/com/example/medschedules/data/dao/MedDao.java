package com.example.medschedules.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.medschedules.data.entities.IntakeHistory;
import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.entities.Meds;

import java.util.List;

@Dao
public interface MedDao {
    @Insert
    long insertMed(Meds med);

    @Insert
    void insertSchedules(List<MedSchedules> schedules);

    @Query("SELECT * FROM Meds")
    List<Meds> getAllCourses();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Meds med);

    @Query("SELECT * FROM MedSchedules WHERE med_id = :medId")
    List<MedSchedules> getSchedulesForMedSync(int medId);

    // Якщо ти захочеш зробити вибірку тільки АКТИВНИХ ліків (де дата кінця ще не настала)
    @Query("SELECT * FROM meds WHERE end_date IS NULL OR end_date >= :currentTime")
    List<Meds> getActiveCoursesSync(long currentTime);
}
