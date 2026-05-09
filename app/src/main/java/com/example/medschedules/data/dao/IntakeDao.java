package com.example.medschedules.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.medschedules.data.entities.IntakeHistory;
import com.example.medschedules.data.local.MedWithHistory;

import java.util.List;

@Dao
public interface IntakeDao {
    @Query("SELECT * FROM IntakeHistory WHERE scheduled_date = :date")
    List<IntakeHistory> getIntakesForDate(long date);

    @Update
    void updateIntake(IntakeHistory intake);

    @Insert
    void insertIntakeHistory(List<IntakeHistory> intakes);

    @Query("SELECT IntakeHistory.*, Meds.name, Meds.unit, MedSchedules.dosage " +
            "FROM IntakeHistory " +
            "INNER JOIN Meds ON IntakeHistory.med_id = Meds.id " +
            "INNER JOIN MedSchedules ON IntakeHistory.med_id = MedSchedules.med_id " +
            "WHERE IntakeHistory.scheduled_date BETWEEN :start AND :end " +
            "GROUP BY IntakeHistory.id " +
            "ORDER BY IntakeHistory.scheduled_time ASC")
    LiveData<List<MedWithHistory>> getTodayHistoryLiveData(long start, long end);

    @Query("UPDATE IntakeHistory SET status = :status, actual_intake_time = :time WHERE id = :id")
    void updateStatus(long id, String status, String time);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(IntakeHistory intake);

    @Query("UPDATE IntakeHistory SET status = :status, actual_intake_time = :time " +
            "WHERE med_id = :medId AND scheduled_time = :scheduledTime " +
            "AND scheduled_date = :todayStart")
    void updateStatusByMedAndTime(long medId, String scheduledTime, String status, String time, long todayStart);
}
