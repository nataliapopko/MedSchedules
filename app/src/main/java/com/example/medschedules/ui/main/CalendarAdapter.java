//package com.example.medschedules.ui.main;
//
//import android.graphics.Color;
//import android.view.LayoutInflater;
//import android.view.View;
//import android.view.ViewGroup;
//import android.widget.FrameLayout;
//import android.widget.TextView;
//
//import androidx.annotation.NonNull;
//import androidx.recyclerview.widget.RecyclerView;
//
//import com.example.medschedules.R;
//import com.example.medschedules.models.DateModel;
//
//import java.util.Calendar;
//import java.util.List;
//
//public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DateViewHolder> {
//    private List<DateModel> dateList;
//    private OnDateClickListener listener;
//
//    public interface OnDateClickListener {
//        void onDateClick(DateModel dateModel);
//    }
//
//    public CalendarAdapter(List<DateModel> dateList, OnDateClickListener listener) {
//        this.dateList = dateList;
//        this.listener = listener;
//    }
//
//    public List<DateModel> getDateList() {
//        return dateList;
//    }
//
//    @NonNull
//    @Override
//    public DateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//        // Переконайся, що назва файлу саме item_calendar_day.xml
//        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
//        return new DateViewHolder(view);
//    }
//
//    @Override
//    public void onBindViewHolder(@NonNull DateViewHolder holder, int position) {
//        DateModel model = dateList.get(position);
//        Calendar today = Calendar.getInstance();
//        boolean isToday = isSameDay(model.calendar, today);
//
//        holder.tvDayNumber.setText(String.valueOf(model.calendar.get(Calendar.DAY_OF_MONTH)));
//
//        String dayOfWeek = new java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
//                .format(model.calendar.getTime());
//        holder.tvDayOfWeek.setText(dayOfWeek);
//
//        // --- ЛОГІКА КАРТОК ---
//
//        // 1. Ставимо базовий білий фон для всіх карток (твоя квадратна картка)
//        holder.dateContainer.setBackgroundResource(R.drawable.bg_date_card);
//        holder.tvDayNumber.setTextColor(Color.BLACK);
//
//        // 2. Якщо це "Сьогодні" — міняємо фон на обводку
//        if (isToday) {
//            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_today_outline);
//            holder.tvDayNumber.setTextColor(Color.parseColor("#FF5722"));
//        }
//
//        // 3. Якщо дату вибрано — вона перекриває все помаранчевою заливкою
//        if (model.isSelected) {
//            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_selected);
//            holder.tvDayNumber.setTextColor(Color.WHITE);
//        }
//
//        holder.itemView.setOnClickListener(v -> {
//            for (DateModel d : dateList) d.isSelected = false;
//            model.isSelected = true;
//            notifyDataSetChanged();
//            listener.onDateClick(model);
//        });
//    }
//
//    @Override
//    public int getItemCount() { return dateList.size(); }
//
//    // Допоміжний метод для порівняння дат
//    private boolean isSameDay(Calendar cal1, Calendar cal2) {
//        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
//                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
//    }
//
//    static class DateViewHolder extends RecyclerView.ViewHolder {
//        TextView tvDayNumber, tvDayOfWeek;
//        View dateContainer; // Контейнер для числа (це може бути FrameLayout або View)
//
//        public DateViewHolder(@NonNull View itemView) {
//            super(itemView);
//            tvDayNumber = itemView.findViewById(R.id.tvDayNumber);
//            tvDayOfWeek = itemView.findViewById(R.id.tvDayOfWeek);
//            dateContainer = itemView.findViewById(R.id.dateContainer);
//        }
//    }
//}










package com.example.medschedules.ui.main;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.R;
import com.example.medschedules.models.DateModel;

import java.util.Calendar;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DateViewHolder> {

    private final OnDateClickListener listener;

    private int itemCount = 100001;
    private int centerIndex = 100001 / 2;

    // Зберігаємо індекс вибраного дня
    private int selectedPosition = centerIndex;

    public interface OnDateClickListener {
        void onDateClick(DateModel dateModel);
    }

    public CalendarAdapter(Object ignored, OnDateClickListener listener) {
        this.listener = listener;
    }

    // --- ОСЬ ЦЕЙ МЕТОД, ЯКОГО НЕ ВИСТАЧАЛО ---
    public void setSelectedPosition(int position) {
        int oldPosition = this.selectedPosition;
        this.selectedPosition = position;

        // Сповіщаємо адаптер, що треба перемалювати лише дві клітинки
        notifyItemChanged(oldPosition);
        notifyItemChanged(this.selectedPosition);
    }

    public void setCustomItemCount(int count) {
        this.itemCount = count;
        this.centerIndex = count / 2;
        this.selectedPosition = centerIndex;
        notifyDataSetChanged();
    }

    public java.util.List<DateModel> getDateList() {
        java.util.List<DateModel> mockList = new java.util.ArrayList<>();
        for (int i = 0; i < itemCount; i++) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, i - centerIndex);
            DateModel model = new DateModel(cal, isSameDay(cal, Calendar.getInstance()));
            model.isSelected = (i == selectedPosition);
            mockList.add(model);
        }
        return mockList;
    }

    @NonNull
    @Override
    public DateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
        return new DateViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DateViewHolder holder, int position) {
        Calendar currentCal = Calendar.getInstance();
        currentCal.add(Calendar.DAY_OF_YEAR, position - centerIndex);

        Calendar today = Calendar.getInstance();
        boolean isToday = isSameDay(currentCal, today);
        boolean isSelected = (position == selectedPosition);

        holder.tvDayNumber.setText(String.valueOf(currentCal.get(Calendar.DAY_OF_MONTH)));

        String dayOfWeek = new java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
                .format(currentCal.getTime());
        holder.tvDayOfWeek.setText(dayOfWeek);

        // --- ЛОГІКА СТИЛІВ КАРТОК ---

        // 1. Базовий фон
        holder.dateContainer.setBackgroundResource(R.drawable.bg_date_card);
        holder.tvDayNumber.setTextColor(Color.BLACK);

        // 2. Якщо сьогодні
        if (isToday) {
            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_today_outline);
            holder.tvDayNumber.setTextColor(Color.parseColor("#FF5722"));
        }

        // 3. Якщо вибрано
        if (isSelected) {
            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_selected);
            holder.tvDayNumber.setTextColor(Color.WHITE);
        }

        // Клік по дню вручну
        holder.itemView.setOnClickListener(v -> {
            int currentPosition = holder.getAdapterPosition();
            if (currentPosition == RecyclerView.NO_POSITION) return;

            // Викликаємо наш новий метод, щоб гарно змінити фокус
            setSelectedPosition(currentPosition);

            if (listener != null) {
                DateModel model = new DateModel(currentCal, isToday);
                model.isSelected = true;
                listener.onDateClick(model);
            }
        });
    }

    @Override
    public int getItemCount() {
        return itemCount;
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    static class DateViewHolder extends RecyclerView.ViewHolder {
        TextView tvDayNumber, tvDayOfWeek;
        View dateContainer;

        public DateViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDayNumber = itemView.findViewById(R.id.tvDayNumber);
            tvDayOfWeek = itemView.findViewById(R.id.tvDayOfWeek);
            dateContainer = itemView.findViewById(R.id.dateContainer);
        }
    }
}