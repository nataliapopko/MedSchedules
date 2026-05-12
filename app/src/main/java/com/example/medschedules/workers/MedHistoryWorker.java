package com.example.medschedules.workers;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.data.local.TimeDosage;
// Прибираємо імпорт твого Result, щоб не було конфлікту з androidx.work.ListenableWorker.Result

import java.util.List;

public class MedHistoryWorker extends Worker {

    public MedHistoryWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public androidx.work.ListenableWorker.Result doWork() {
        try {
            MedsRepository repository = new MedsRepository(getApplicationContext());

            // 1. Отримуємо всі активні ліки синхронно
            List<Meds> activeMeds = repository.getAllActiveMedsSync();

            if (activeMeds != null) {
                for (Meds med : activeMeds) {
                    // 2. Отримуємо їх розклад
                    List<TimeDosage> times = repository.getTimesForMedWithDosageSync(med.id);

                    if (times != null && !times.isEmpty()) {
                        // 3. Запускаємо генерацію
                        repository.generateHistoryForWorker(med.id, med, times);
                    }
                }
            }

            // Повертаємо системний успіх
            return androidx.work.ListenableWorker.Result.success();

        } catch (Exception e) {
            e.printStackTrace();
            // Якщо щось пішло зовсім не так, просимо систему спробувати пізніше
            return androidx.work.ListenableWorker.Result.retry();
        }
    }
}