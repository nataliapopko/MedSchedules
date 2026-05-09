package com.example.medschedules;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.local.AppDatabase;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.utils.NotificationHelper;

import java.util.List;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BOOT_DEBUG";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Перевіряємо, чи це сигнал про завантаження
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction()) ||
                "android.intent.action.QUICKBOOT_POWERON".equals(intent.getAction())) {

            Log.d(TAG, "Телефон перезавантажено. Починаємо відновлення нагадувань...");

            // Використовуємо існуючий екзекутор БД для фонової роботи
            AppDatabase.databaseWriteExecutor.execute(() -> {
                try {
                    MedsRepository repository = new MedsRepository(context);

                    // 1. Беремо тільки ті ліки, термін яких не вийшов
                    // ПЕРЕВІР: у репозиторії має бути саме getActiveMedsSync()
                    List<Meds> activeMeds = repository.getAllActiveMedsSync();

                    if (activeMeds != null && !activeMeds.isEmpty()) {
                        for (Meds med : activeMeds) {
                            // 2. Отримуємо часи прийому
                            List<String> times = repository.getTimesForMedSync(med.id);

                            for (String time : times) {
                                // 3. Перепризначаємо будильники
                                NotificationHelper.setAlarm(context, time, med.name, med.description, med.id);                            }
                        }
                        Log.d(TAG, "Успішно відновлено нагадування для " + activeMeds.size() + " курсів.");
                    } else {
                        Log.d(TAG, "Активних курсів для відновлення не знайдено.");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Помилка при відновленні нагадувань: " + e.getMessage());
                }
            }); // .start() видалено, бо execute() сам запускає задачу
        }
    }
}