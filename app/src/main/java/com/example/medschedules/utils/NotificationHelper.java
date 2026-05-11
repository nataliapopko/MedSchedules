package com.example.medschedules.utils;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;

import androidx.core.app.NotificationManagerCompat;

import com.example.medschedules.AlarmReceiver;
import java.util.Calendar;
import java.util.List;

public class NotificationHelper {

    // Генеруємо унікальний код на основі ID ліків та часу (у хвилинах дня)
    // Це дозволяє точно ідентифікувати аларм, навіть якщо назва ліків змінилася
    private static int getRequestCode(long medId, String time) {
        String[] parts = time.split(":");
        int minutes = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
        return (int) (medId * 10000 + minutes);
    }

    public static void setAlarm(Context context, String time, String medName, String description, long medId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // Якщо час уже минув сьогодні, ставимо на завтра
        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("med_name", medName);
        intent.putExtra("description", description);
        intent.putExtra("history_id", medId);
        intent.putExtra("scheduled_time", time);

        int requestCode = getRequestCode(medId, time);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Використовуємо setExactAndAllowWhileIdle для максимальної точності (важливо для ліків)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                // Якщо немає дозволу на точні аларми, ставимо звичайний
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }

        Log.d("ALARM_DEBUG", "Встановлено аларм для " + medName + " [" + time + "], RC: " + requestCode);
    }

    public static void cancelAlarm(Context context, String time, long medId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);

        int requestCode = getRequestCode(medId, time);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (pendingIntent != null && alarmManager != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
            Log.d("ALARM_DEBUG", "Скасовано аларм RC: " + requestCode);
        }
    }

    public static void cancelMultipleAlarms(Context context, long medId, List<String> times) {
        if (times == null) return;
        for (String time : times) {
            cancelAlarm(context, time, medId);
        }
    }

    public static boolean checkAllPermissions(Context context) {
        // 1. Загальний дозвіл на сповіщення (Android 13+)
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            showPermissionDialog(context, "Сповіщення вимкнено",
                    "Дозвольте надсилати сповіщення у налаштуваннях.");
            return false;
        }

        // 2. Точні будильники (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                showExactAlarmPermissionDialog(context);
                return false;
            }
        }
        return true;
    }

    private static void showPermissionDialog(Context context, String title, String message) {
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Налаштування", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.fromParts("package", context.getPackageName(), null));
                    context.startActivity(intent);
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }

    private static void showExactAlarmPermissionDialog(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            new AlertDialog.Builder(context)
                    .setTitle("Потрібна точність")
                    .setMessage("Для стабільної роботи нагадувань дозвольте 'Будильники та точні сповіщення'.")
                    .setPositiveButton("Дозволити", (dialog, which) -> {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        context.startActivity(intent);
                    })
                    .show();
        }
    }

    public static void requestBatteryOptimizationExemption(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            String packageName = context.getPackageName();

            // Перевіряємо, чи ми вже в білому списку
            if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
                // Створюємо діалог, щоб пояснити користувачу, навіщо це потрібно
                new AlertDialog.Builder(context)
                        .setTitle("Енергозбереження")
                        .setMessage("Ваш телефон може 'присипляти' додаток для економії заряду, через що нагадування можуть запізнюватися. Будь ласка, вимкніть обмеження для цього додатка.")
                        .setPositiveButton("Налаштувати", (dialog, which) -> {
                            Intent intent = new Intent();
                            intent.setAction(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                            intent.setData(Uri.parse("package:" + packageName));
                            context.startActivity(intent);
                        })
                        .setNegativeButton("Скасувати", null)
                        .show();
            }
        }
    }
}