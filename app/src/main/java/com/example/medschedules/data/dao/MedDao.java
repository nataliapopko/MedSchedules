package com.example.medschedules.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Delete;
import androidx.room.Update;

import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.local.MedWithTimes;
import com.example.medschedules.data.local.TimeDosage;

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


    @Query("SELECT * FROM meds WHERE end_date IS NULL OR end_date >= :currentTime")
    List<Meds> getActiveCoursesSync(long currentTime);


    @Transaction
    @Query("SELECT * FROM meds")
    public List<MedWithTimes> getAllMedsWithTimes();

    @Delete
    void delete(Meds med);

    @Query("DELETE FROM Meds WHERE id = :medId")
    void deleteById(int medId);

    @Query("SELECT * FROM Meds WHERE id = :id")
    Meds getById(int id);

    @Query("SELECT scheduled_time FROM MedSchedules WHERE med_id = :medId")
    List<String> getScheduleTimes(int medId);

    @Update
    void update(Meds med);

    @Query("DELETE FROM MedSchedules WHERE med_id = :medId")
    void deleteSchedulesByMedId(int medId);


    @Transaction
    @Query("SELECT * FROM Meds WHERE id = :id")
    MedWithTimes getMedWithTimesById(int id);

    @Query("UPDATE Meds SET is_active = 0 WHERE id = :medId")
    void deactivateMed(long medId);

    @Query("SELECT scheduled_time as time, dosage as dosage FROM MedSchedules WHERE med_id = :medId")
    List<TimeDosage> getSchedulesForWorkerSync(int medId);

    @Query("DELETE FROM meds")
    void deleteAllMeds();


}
