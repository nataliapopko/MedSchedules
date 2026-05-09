package com.example.medschedules;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 1. Отримуємо дані з інтенту
        String medName = intent.getStringExtra("med_name");
        String description = intent.getStringExtra("description");
        String scheduledTime = intent.getStringExtra("scheduled_time"); // ЦЕ ВАЖЛИВО для пошуку в БД
        long medId = intent.getLongExtra("history_id", -1); // Це ID самих ліків

        // 2. Інтент для кнопки "ВИКОНАТИ"
        Intent doneIntent = new Intent(context, NotificationActionReceiver.class);
        doneIntent.setAction("ACTION_DONE");
        doneIntent.putExtra("med_id", medId);
        doneIntent.putExtra("scheduled_time", scheduledTime);

        PendingIntent donePendingIntent = PendingIntent.getBroadcast(
                context,
                (int) (medId + scheduledTime.hashCode() + 1),
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 3. Інтент для кнопки "ПРОПУСТИТИ"
        Intent skipIntent = new Intent(context, NotificationActionReceiver.class);
        skipIntent.setAction("ACTION_SKIP");
        skipIntent.putExtra("med_id", medId);
        skipIntent.putExtra("scheduled_time", scheduledTime);

        PendingIntent skipPendingIntent = PendingIntent.getBroadcast(
                context,
                (int) (medId + scheduledTime.hashCode() + 2),
                skipIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 4. Побудова сповіщення
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "med_channel")
                .setSmallIcon(R.drawable.ic_checkbox_taken)
                .setContentTitle(medName)
                .setContentText("Час прийому: " + scheduledTime)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(description != null && !description.isEmpty() ? description : "Не забудьте прийняти ліки"))
                // Кнопки без іконок
                .addAction(0, "ВИКОНАТИ", donePendingIntent)
                .addAction(0, "ПРОПУСТИТИ", skipPendingIntent)
                .setCategory(NotificationCompat.CATEGORY_REMINDER);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // Унікальний ID для сповіщення, щоб вони не перекривали одне одного
        int notificationId = (int) (medId + scheduledTime.hashCode());
        manager.notify(notificationId, builder.build());
    }
}