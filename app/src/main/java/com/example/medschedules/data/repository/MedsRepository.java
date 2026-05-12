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
import com.example.medschedules.data.local.MedWithTimes;
import com.example.medschedules.utils.NotificationHelper;
import com.example.medschedules.utils.Result;
import com.example.medschedules.data.local.TimeDosage;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MedsRepository {
    private final MedDao medDao;
    private final IntakeDao intakeDao;
    private final AppDatabase db;
    private final Context context;

    public MedsRepository(Context context) {
        this.context = context.getApplicationContext();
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

    private void generateInitialHistory(long medId, Meds med, List<TimeDosage> times) {
        List<IntakeHistory> historyList = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(med.start_date);

        int limitDays;
        if (med.end_date == null) {
            limitDays = 90;
        } else {
            long diff = med.end_date - med.start_date;
            limitDays = (int) (diff / (24 * 60 * 60 * 1000)) + 1;
        }

        for (int i = 0; i < limitDays; i++) {
            calendar.set(Calendar.HOUR_OF_DAY, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            long currentDate = calendar.getTimeInMillis();

            boolean shouldAdd = false;
            if ("DAILY".equals(med.frequency_type)) {
                shouldAdd = true;
            } else if ("DAYS_OF_WEEK".equals(med.frequency_type)) {
                shouldAdd = isDayNeeded(calendar.get(Calendar.DAY_OF_WEEK), med.days_of_week);
            } else if ("CYCLIC".equals(med.frequency_type)) {
                if (med.cycle_on_days != null && med.cycle_off_days != null) {
                    int totalCycle = med.cycle_on_days + med.cycle_off_days;
                    if (totalCycle > 0) {
                        shouldAdd = (i % totalCycle) < med.cycle_on_days;
                    }
                }
            }

            if (shouldAdd) {
                for (TimeDosage td : times) {
                    // КРОК 3: ПЕРЕВІРКА НА ДУБЛІКАТИ
                    // Не додаємо новий запис, якщо на цю дату і час уже щось є (наприклад, уже випиті ліки)
                    boolean exists = intakeDao.checkIfExistsSync(medId, currentDate, td.time);

                    if (!exists) {
                        IntakeHistory entry = new IntakeHistory();
                        entry.med_id = (int) medId;
                        entry.userId = "local_user";
                        entry.scheduled_date = currentDate;
                        entry.scheduled_time = td.time;
                        entry.status = "EXPECTED";
                        entry.lastUpdated = System.currentTimeMillis();
                        historyList.add(entry);
                    }
                }
            }
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
        intakeDao.insertIntakeHistory(historyList);
    }

    // Змінюємо RepositoryCallback<Boolean> на RepositoryCallback<Long>
    public void insertFullMedication(Meds med, List<TimeDosage> times, RepositoryCallback<Long> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                med.userId = "local_user";
                med.lastUpdated = System.currentTimeMillis();
                long medId = medDao.insertMed(med);

                List<MedSchedules> schedules = new ArrayList<>();
                for (TimeDosage td : times) {
                    MedSchedules schedule = new MedSchedules();
                    schedule.med_id = (int) medId;
                    schedule.userId = "local_user";
                    schedule.scheduled_time = td.time;
                    schedule.dosage = td.dosage; // ТЕПЕР ПИШЕМО РЕАЛЬНУ ДОЗУ
                    schedule.lastUpdated = System.currentTimeMillis();
                    schedules.add(schedule);
                }
                medDao.insertSchedules(schedules);

                generateInitialHistory(medId, med, times);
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

    public void getAllMedsWithTimes(RepositoryCallback<List<MedWithTimes>> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Викликаємо метод DAO, який повертає список об'єктів MedWithTimes
                List<MedWithTimes> data = medDao.getAllMedsWithTimes();

                if (callback != null) {
                    callback.onComplete(new Result.Success<>(data));
                }
            } catch (Exception e) {
                if (callback != null) {
                    callback.onComplete(new Result.Error<>(e));
                }
            }
        });
    }

    public void deleteMedication(int medId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            medDao.deleteById(medId);
        });
    }

    public void deactivateMedication(int medId) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                long now = System.currentTimeMillis();

                // 1. Отримуємо старі часи прийому, щоб скасувати аларми в системі
                List<MedSchedules> oldSchedules = medDao.getSchedulesForMedSync(medId);
                for (MedSchedules s : oldSchedules) {
                    NotificationHelper.cancelAlarm(context, s.scheduled_time, medId);
                }

                // 2. Видаляємо тільки МАЙБУТНІ очікувані прийоми
                intakeDao.deleteFutureExpectedIntakes(medId, now);

                // 3. Позначаємо курс як неактивний (is_active = 0)
                // Це прибере ліки з головного екрана (завдяки твоєму новому DAO запиту)
                medDao.deactivateMed(medId);

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public IntakeHistory getIntakeByIdSync(long id) {
        return intakeDao.getByIdSync(id);
    }

    public void deleteIntakeHistoryItemSync(long id) {
        intakeDao.deleteByIdSync(id);
    }

    public void updateMedication(Meds med, List<TimeDosage> times, RepositoryCallback<Boolean> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Використовуємо транзакцію, щоб операції йшли строго одна за одною
                db.runInTransaction(() -> {
                    // 1. Скасовуємо аларми
                    List<MedSchedules> oldSchedules = medDao.getSchedulesForMedSync(med.id);
                    for (MedSchedules s : oldSchedules) {
                        NotificationHelper.cancelAlarm(context, s.scheduled_time, (long) med.id);
                    }

                    // 2. Оновлюємо курс
                    med.lastUpdated = System.currentTimeMillis();
                    medDao.update(med);

                    // 3. Оновлюємо розклад годин
                    medDao.deleteSchedulesByMedId(med.id);
                    List<MedSchedules> schedules = new ArrayList<>();
                    for (TimeDosage td : times) {
                        MedSchedules s = new MedSchedules();
                        s.med_id = med.id;
                        s.userId = "local_user";
                        s.scheduled_time = td.time;
                        s.dosage = td.dosage;
                        s.lastUpdated = System.currentTimeMillis();
                        schedules.add(s);
                    }
                    medDao.insertSchedules(schedules);

                    // 4. Очищення майбутнього (Тільки EXPECTED)
                    long todayStart = getStartOfDay(System.currentTimeMillis());
                    intakeDao.deleteFutureExpectedIntakes(med.id, todayStart);

                    // 5. ГЕНЕРАЦІЯ (Тепер викликаємо її всередині транзакції!)
                    generateUpdatedHistory(med.id, med, times);
                });

                // 6. Ставимо нові аларми (це вже поза транзакцією, бо це не БД)
                for (TimeDosage td : times) {
                    NotificationHelper.setAlarm(context, td.time, med.name, med.description, (long) med.id);
                }

                if (callback != null) callback.onComplete(new Result.Success<>(true));
            } catch (Exception e) {
                if (callback != null) callback.onComplete(new Result.Error<>(e));
            }
        });
    }

    private void generateUpdatedHistory(long medId, Meds med, List<TimeDosage> times) {
        List<IntakeHistory> historyList = new ArrayList<>();
        Calendar nowCal = Calendar.getInstance();
        String currentTimeStr = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(nowCal.getTime());
        long todayStartMillis = getStartOfDay(nowCal.getTimeInMillis());

        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(todayStartMillis);

        int limitDays = (med.end_date == null) ? 90 : (int) ((med.end_date - todayStartMillis) / (24 * 60 * 60 * 1000)) + 1;

        for (int i = 0; i < limitDays; i++) {
            long currentDate = calendar.getTimeInMillis();
            boolean shouldAdd = false;

            // ПЕРЕВІРКА ТИПУ ГРАФІКА
            if ("DAILY".equals(med.frequency_type)) {
                shouldAdd = true;
            } else if ("DAYS_OF_WEEK".equals(med.frequency_type)) {
                shouldAdd = isDayNeeded(calendar.get(Calendar.DAY_OF_WEEK), med.days_of_week);
            } else if ("CYCLIC".equals(med.frequency_type)) {
                if (med.cycle_on_days != null && med.cycle_off_days != null) {
                    int totalCycle = med.cycle_on_days + med.cycle_off_days;
                    if (totalCycle > 0) {
                        // Рахуємо день від початку курсу (start_date)
                        long dayFromStart = (currentDate - getStartOfDay(med.start_date)) / (24 * 60 * 60 * 1000);
                        shouldAdd = (dayFromStart % totalCycle) < med.cycle_on_days;
                    }
                }
            }

            if (shouldAdd) {
                for (TimeDosage td : times) {
                    if (currentDate == todayStartMillis && td.time.compareTo(currentTimeStr) <= 0) {
                        continue;
                    }

                    if (!intakeDao.checkIfExistsSync(medId, currentDate, td.time)) {
                        IntakeHistory entry = new IntakeHistory();
                        entry.med_id = (int) medId;
                        entry.scheduled_date = currentDate;
                        entry.scheduled_time = td.time;
                        entry.status = "EXPECTED";
                        entry.userId = "local_user";
                        entry.lastUpdated = System.currentTimeMillis();
                        historyList.add(entry);
                    }
                }
            }
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (!historyList.isEmpty()) {
            intakeDao.insertIntakeHistory(historyList);
        }
    }

    // Допоміжний метод, якщо його ще немає
    private long getStartOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }


    public void updateStatusByMedAndTimeSync(long medId, String scheduledTime, String status, String actualTime, long todayStart) {
        intakeDao.updateStatusByMedAndTime(medId, scheduledTime, status, actualTime, todayStart);
    }

    public void getMedicationById(int id, RepositoryCallback<MedWithTimes> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                MedWithTimes data = medDao.getMedWithTimesById(id);
                if (callback != null) {
                    callback.onComplete(new Result.Success<>(data));
                }
            } catch (Exception e) {
                if (callback != null) callback.onComplete(new Result.Error<>(e));
            }
        });
    }

    // Додай цей метод, щоб воркер міг отримати розклад
    public List<TimeDosage> getTimesForMedWithDosageSync(int medId) {
        return medDao.getSchedulesForWorkerSync(medId);
    }

    // Зробимо обгортку для генерації, щоб викликати її з воркера
    public void generateHistoryForWorker(int medId, Meds med, List<TimeDosage> times) {
        generateUpdatedHistory(medId, med, times);
    }

    public void nukeDatabase(RepositoryCallback<Boolean> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                db.runInTransaction(() -> {
                    intakeDao.deleteAllHistory();
                    medDao.deleteAllMeds();
                });
                if (callback != null) callback.onComplete(new Result.Success<>(true));
            } catch (Exception e) {
                if (callback != null) callback.onComplete(new Result.Error<>(e));
            }
        });
    }
}