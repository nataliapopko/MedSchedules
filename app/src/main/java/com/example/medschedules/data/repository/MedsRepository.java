package com.example.medschedules.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.medschedules.data.entities.IntakeHistory;
import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.data.local.AppDatabase;
import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.dao.MedDao;
import com.example.medschedules.data.dao.IntakeDao;
import com.example.medschedules.utils.Result; // Імпортуємо твій новий клас

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MedsRepository {
    private final MedDao medDao;
    private final IntakeDao intakeDao;
    private final AppDatabase db; // Зберігаємо посилання на БД

    public MedsRepository(Context context) {
        this.db = AppDatabase.getInstance(context);
        this.medDao = db.medDao();
        this.intakeDao = db.intakeDao();
    }
    public interface RepositoryCallback<T> {
        void onComplete(Result<T> result);
    }

    public LiveData<List<MedWithHistory>> getTodayHistoryLiveData(long start, long end) {
        return intakeDao.getTodayHistoryLiveData(start, end);
    }
    public long insertMedSync(Meds med) {
        return medDao.insertMed(med); // Назва має бути як у твоєму MedDao
    }

    public void insertIntakeSync(IntakeHistory intake) {
        intakeDao.insertIntakeHistory(java.util.Collections.singletonList(intake));
        // Або якщо в DAO є метод для одного запису: intakeDao.insert(intake);
    }

    private void generateInitialHistory(long medId, Meds med, List<String> times) {
        List<IntakeHistory> historyList = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(med.start_date);

        // ПРОФІ-ПІДХІД: Якщо лікування постійне, беремо ліміт 90 днів.
        // Якщо є дата кінця — вираховуємо точну кількість днів.
        int limitDays;
        if (med.end_date == null) {
            limitDays = 90;
        } else {
            long diff = med.end_date - med.start_date;
            limitDays = (int) (diff / (24 * 60 * 60 * 1000)) + 1;
        }

        for (int i = 0; i < limitDays; i++) {
            // Скидаємо час до 00:00 для коректного пошуку та індексації
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            boolean shouldAdd = false;

            // ПЕРЕВІРКА ЧАСТОТИ
            if ("DAILY".equals(med.frequency_type)) {
                shouldAdd = true;
            }
            else if ("DAYS_OF_WEEK".equals(med.frequency_type)) {
                // Використовуємо твій метод для перевірки дня тижня
                int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
                shouldAdd = isDayNeeded(dayOfWeek, med.days_of_week);
            }
            else if ("CYCLIC".equals(med.frequency_type)) {
                // Логіка для циклу (напр. 2 дні п'ємо, 1 відпочиваємо)
                if (med.cycle_on_days != null && med.cycle_off_days != null) {
                    int totalCycle = med.cycle_on_days + med.cycle_off_days;
                    if (totalCycle > 0) {
                        shouldAdd = (i % totalCycle) < med.cycle_on_days;
                    }
                }
            }

            if (shouldAdd) {
                for (String time : times) {
                    IntakeHistory entry = new IntakeHistory();
                    entry.med_id = (int) medId;
                    entry.userId = "local_user";
                    entry.scheduled_date = calendar.getTimeInMillis();
                    entry.scheduled_time = time;
                    entry.status = "EXPECTED";
                    entry.lastUpdated = System.currentTimeMillis();
                    historyList.add(entry);
                }
            }

            // Переходимо до наступного дня
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Масова вставка для швидкодії
        intakeDao.insertIntakeHistory(historyList);
    }

    // Змінюємо RepositoryCallback<Boolean> на RepositoryCallback<Long>
    public void insertFullMedication(Meds med, List<String> times, RepositoryCallback<Long> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                med.userId = "local_user";
                med.lastUpdated = System.currentTimeMillis();
                med.isSynced = false;

                long medId = medDao.insertMed(med); // Отримуємо новий ID

                List<MedSchedules> schedules = new ArrayList<>();
                for (String time : times) {
                    MedSchedules schedule = new MedSchedules();
                    schedule.med_id = (int) medId;
                    schedule.userId = "local_user";
                    schedule.scheduled_time = time;
                    schedule.dosage = 1.0;
                    schedule.lastUpdated = System.currentTimeMillis();
                    schedules.add(schedule);
                }
                medDao.insertSchedules(schedules);

                generateInitialHistory(medId, med, times);

                // ПОВЕРТАЄМО medId замість true
                if (callback != null) callback.onComplete(new Result.Success<>(medId));
            } catch (Exception e) {
                if (callback != null) callback.onComplete(new Result.Error<>(e));
            }
        });
    }

    public void getAllMeds(RepositoryCallback<List<Meds>> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                List<Meds> meds = medDao.getAllCourses();
                if (callback != null) callback.onComplete(new Result.Success<>(meds));
            } catch (Exception e) {
                if (callback != null) callback.onComplete(new Result.Error<>(e));
            }
        });
    }

    public void updateIntakeStatusSync(long historyId, String status) {
        // 1. Визначаємо час прийому
        String actualTime = status.equals("TAKEN") ?
                new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(new java.util.Date()) : null;

        // 2. Оновлюємо статус в БД (Dao)
        intakeDao.updateStatus(historyId, status, actualTime);
    }

    public void updateStatusByMedAndTimeSync(long medId, String scheduledTime, String status) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long todayStart = cal.getTimeInMillis();

        String actualTime = status.equals("TAKEN") ?
                new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(new java.util.Date()) : null;

        intakeDao.updateStatusByMedAndTime(medId, scheduledTime, status, actualTime, todayStart);
    }

    private boolean isDayNeeded(int currentDayOfWeek, String daysString) {
        if (daysString == null || daysString.isEmpty()) return false;

        // Розбиваємо рядок "2,4,6" на масив ["2", "4", "6"]
        String[] selectedDays = daysString.split(",");
        for (String day : selectedDays) {
            if (day.equals(String.valueOf(currentDayOfWeek))) {
                return true;
            }
        }
        return false;
    }

    private boolean checkIfDaySelected(int dayOfWeek, String mask) {
        if (mask == null || mask.isEmpty()) return false;
        // Шукаємо число дня тижня (напр. "2") у рядку "2,4,6,"
        return mask.contains(String.valueOf(dayOfWeek));
    }


    public List<Meds> getAllActiveMedsSync() {
        long currentTime = System.currentTimeMillis();
        // Викликаємо метод з DAO, який ти щойно створила
        return medDao.getActiveCoursesSync(currentTime);
    }

    /**
     * Синхронно отримує часи прийому для конкретних ліків.
     */
    public List<String> getTimesForMedSync(int medId) {
        // Отримуємо список об'єктів розкладу
        List<MedSchedules> schedules = medDao.getSchedulesForMedSync(medId);

        // Перетворюємо їх у простий список рядків з часом (напр. "08:00")
        List<String> times = new ArrayList<>();
        if (schedules != null) {
            for (MedSchedules s : schedules) {
                times.add(s.scheduled_time);
            }
        }
        return times;
    }

}