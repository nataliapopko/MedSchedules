package com.example.medschedules;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String medName = intent.getStringExtra("med_name");
        String description = intent.getStringExtra("description");
        String scheduledTime = intent.getStringExtra("scheduled_time");
        long medId = intent.getLongExtra("history_id", -1);

        int timeMinutes = parseTimeToMinutes(scheduledTime);
        // Базовий ID: ID ліків + хвилини (наприклад, 50480 для ліків №5 о 08:00)
        int baseId = (int) (medId * 10000 + timeMinutes);

        // 1. Інтент для кнопки "ВИКОНАТИ"
        Intent doneIntent = new Intent(context, NotificationActionReceiver.class);
        doneIntent.setAction("ACTION_DONE");
        doneIntent.putExtra("med_id", medId);
        doneIntent.putExtra("scheduled_time", scheduledTime);

        PendingIntent donePendingIntent = PendingIntent.getBroadcast(
                context,
                baseId + 1, // Унікальний код для кнопки виконати
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 2. Інтент для кнопки "ПРОПУСТИТИ"
        Intent skipIntent = new Intent(context, NotificationActionReceiver.class);
        skipIntent.setAction("ACTION_SKIP");
        skipIntent.putExtra("med_id", medId);
        skipIntent.putExtra("scheduled_time", scheduledTime);

        PendingIntent skipPendingIntent = PendingIntent.getBroadcast(
                context,
                baseId + 2, // Унікальний код для кнопки пропустити
                skipIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // 3. Побудова сповіщення
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, "med_channel")
                // ТИМЧАСОВО: системна іконка інформації (вона прозора і відрендериться коректно)
                // Згодом заміни на свій вектор: R.drawable.ic_notification_pill
                .setSmallIcon(R.drawable.ic_notif)

                // Фарбуємо назву додатка та іконку (тимчасово в колір Holo Orange, під твою тему)
                // Коли додаси свій колір, пиши: ContextCompat.getColor(context, R.color.dark_orange)
                .setColor(ContextCompat.getColor(context, R.color.bright_orange))

                .setContentTitle(medName)
                .setContentText("Час прийому: " + scheduledTime)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(description != null && !description.isEmpty() ? description : "Не забудьте прийняти ліки"))
                .addAction(0, "ВИКОНАТИ", donePendingIntent)
                .addAction(0, "ПРОПУСТИТИ", skipPendingIntent)
                .setCategory(NotificationCompat.CATEGORY_REMINDER);

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // Використовуємо baseId як ID сповіщення
        if (manager != null) {
            manager.notify(baseId, builder.build());
        }
    }

    private int parseTimeToMinutes(String time) {
        if (time == null || !time.contains(":")) return 0;
        try {
            String[] parts = time.split(":");
            int hours = Integer.parseInt(parts[0]);
            int minutes = Integer.parseInt(parts[1]);
            return hours * 60 + minutes;
        } catch (Exception e) {
            return 0;
        }
    }
}