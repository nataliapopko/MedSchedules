package com.example.medschedules;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.medschedules.data.local.AppDatabase;
import com.example.medschedules.data.repository.MedsRepository;

public class NotificationActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Тепер дістаємо med_id та scheduled_time (як ми прописали в AlarmReceiver)
        long medId = intent.getLongExtra("med_id", -1);
        String scheduledTime = intent.getStringExtra("scheduled_time");
        String action = intent.getAction();

        if (medId != -1 && scheduledTime != null) {
            AppDatabase.databaseWriteExecutor.execute(() -> {
                MedsRepository repository = new MedsRepository(context);

                // Визначаємо статус
                String status = "ACTION_DONE".equals(action) ? "TAKEN" : "MISSED";

                // ВИКЛИКАЄМО НОВИЙ МЕТОД (який ми обговорили для Repository)
                // Він оновить саме той рядок у IntakeHistory, де збігається ID ліків та час
                repository.updateStatusByMedAndTimeSync(medId, scheduledTime, status);

                // Закриваємо сповіщення
                NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                // ID сповіщення має бути таким самим, як в AlarmReceiver
                int notificationId = (int) (medId + scheduledTime.hashCode());
                manager.cancel(notificationId);
            });
        }
    }
}