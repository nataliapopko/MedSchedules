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

    @Query("SELECT h.*, m.name, m.unit, s.dosage " +
            "FROM IntakeHistory h " +
            "INNER JOIN Meds m ON h.med_id = m.id " +
            "INNER JOIN MedSchedules s ON (h.med_id = s.med_id AND h.scheduled_time = s.scheduled_time) " +
            "WHERE h.scheduled_date BETWEEN :start AND :end " +
            "AND (h.status != 'EXPECTED' OR m.is_active = 1) " +
            "ORDER BY h.scheduled_time ASC")
    LiveData<List<MedWithHistory>> getTodayHistoryLiveData(long start, long end);






    @Query("UPDATE IntakeHistory SET status = :status, actual_intake_time = :time WHERE id = :id")
    void updateStatus(long id, String status, String time);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(IntakeHistory intake);

    @Query("UPDATE IntakeHistory SET status = :status, actual_intake_time = :time " +
            "WHERE med_id = :medId AND scheduled_time = :scheduledTime " +
            "AND scheduled_date = :todayStart")
    void updateStatusByMedAndTime(long medId, String scheduledTime, String status, String time, long todayStart);

    @Query("DELETE FROM IntakeHistory WHERE med_id = :medId AND status = 'EXPECTED' " +
            "AND scheduled_date >= :todayStart")
    void deleteFutureExpectedIntakes(long medId, long todayStart);

    @Query("SELECT EXISTS(SELECT 1 FROM IntakeHistory WHERE med_id = :medId " +
            "AND scheduled_date = :date AND scheduled_time = :time)")
    boolean checkIfExistsSync(long medId, long date, String time);

    @Query("SELECT * FROM IntakeHistory WHERE id = :id")
    IntakeHistory getByIdSync(long id);

    @Query("DELETE FROM IntakeHistory WHERE id = :id")
    void deleteByIdSync(long id);

    @Query("DELETE FROM IntakeHistory")
    void deleteAllHistory();

    @Query("DELETE FROM IntakeHistory WHERE med_id = :medId AND scheduled_time = :deletedTime " +
            "AND ((scheduled_date > :todayStart) OR (scheduled_date = :todayStart AND status = 'EXPECTED'))")
    void deleteSpecificTimeFromHistory(int medId, String deletedTime, long todayStart);
}
