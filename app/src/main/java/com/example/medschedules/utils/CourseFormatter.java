package com.example.medschedules.utils;

import com.example.medschedules.data.entities.Meds;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.List;

public class CourseFormatter {

    public static String formatFrequency(String type, String daysOfWeek, int on, int off, List<String> times) {
        if (times == null || times.isEmpty()) return "Час не вказано";

        StringBuilder sb = new StringBuilder();

        switch (type) {
            case "DAILY": sb.append("Щодня"); break;
            case "DAYS_OF_WEEK": sb.append(formatDaysOfWeek(daysOfWeek)); break;
            case "CYCLIC": sb.append("Циклічно ").append(on).append(" дні прийому, ").append(off).append(" перерви"); break;
            default: sb.append("Періодично"); break;
        }

        sb.append(" о ");

        if (times.size() <= 4) {
            sb.append(android.text.TextUtils.join(", ", times));
        } else {
            String first = times.get(0);
            String last = times.get(times.size() - 1);
            sb.append(times.size()).append(" разів між ").append(first).append("-").append(last);
        }

        return sb.toString();
    }

    private static String formatDaysOfWeek(String days) {
        if (days == null || days.isEmpty()) return "Певні дні";

        // Робимо гарні відступи після ком
        return days.replace("2", "Пн")
                .replace("3", "Вт")
                .replace("4", "Ср")
                .replace("5", "Чт")
                .replace("6", "Пт")
                .replace("7", "Сб")
                .replace("1", "Нд")
                .replace(",", ", ");
    }

    public static String formatAdditionalInfo(Meds med) {
        if (med.end_date == null && !"CYCLIC".equals(med.frequency_type)) return "";

        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

        // Скидаємо час для сьогоднішньої дати
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        long todayStart = cal.getTimeInMillis();

        // Розрахунок залишку днів (якщо є кінцева дата)
        long daysLeft = -1;
        String endStr = "";
        if (med.end_date != null) {
            long endDayStart = getStartOfDay(med.end_date);
            daysLeft = ((endDayStart - todayStart) / (24 * 60 * 60 * 1000)) + 1;
            endStr = "кінцева дата - " + sdf.format(new Date(med.end_date));
        }

        // ЛОГІКА ДЛЯ ЦИКЛІЧНОГО РЕЖИМУ
        if ("CYCLIC".equals(med.frequency_type)) {
            long nextDoseDate = calculateNextCyclicDose(med, todayStart);
            String nextDoseStr = "Наступна доза - " + (nextDoseDate == todayStart ? "сьогодні" : sdf.format(new Date(nextDoseDate)));

            String durationInfo = (daysLeft != -1) ? (daysLeft > 0 ? "залишилось " + daysLeft + " дн." : "Курс закінчено!") : "Постійний курс";
            return nextDoseStr + ", " + durationInfo;
        }

        // ЛОГІКА ДЛЯ ЩОДНЯ ТА ДНІВ ТИЖНЯ
        if (daysLeft <= 0) {
            return "Курс закінчено! " + endStr;
        }

        return "Залишилось " + daysLeft + " дн., " + endStr;
    }

    // Допоміжний метод для розрахунку наступної дати в циклі
    private static long calculateNextCyclicDose(Meds med, long todayStart) {
        long start = getStartOfDay(med.start_date);
        int cycleTotal = med.cycle_on_days + med.cycle_off_days;

        // Якщо сьогодні раніше дати початку
        if (todayStart < start) return start;

        long daysSinceStart = (todayStart - start) / (24 * 60 * 60 * 1000);
        int dayInCycle = (int) (daysSinceStart % cycleTotal); // Який сьогодні день у межах одного циклу

        if (dayInCycle < med.cycle_on_days) {
            // Ми зараз у періоді прийому
            return todayStart;
        } else {
            // Ми у періоді перерви, рахуємо скільки днів лишилось до нового циклу
            int daysToWait = cycleTotal - dayInCycle;
            return todayStart + (daysToWait * 24L * 60 * 60 * 1000);
        }
    }

    private static long getStartOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}