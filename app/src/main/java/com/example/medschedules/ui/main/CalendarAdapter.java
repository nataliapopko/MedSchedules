package com.example.medschedules.ui.main;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.R;
import com.example.medschedules.models.DateModel;

import java.util.Calendar;
import java.util.List;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DateViewHolder> {
    private List<DateModel> dateList;
    private OnDateClickListener listener;

    public interface OnDateClickListener {
        void onDateClick(DateModel dateModel);
    }

    public CalendarAdapter(List<DateModel> dateList, OnDateClickListener listener) {
        this.dateList = dateList;
        this.listener = listener;
    }

    public List<DateModel> getDateList() {
        return dateList;
    }

    @NonNull
    @Override
    public DateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Переконайся, що назва файлу саме item_calendar_day.xml
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
        return new DateViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DateViewHolder holder, int position) {
        DateModel model = dateList.get(position);
        Calendar today = Calendar.getInstance();
        boolean isToday = isSameDay(model.calendar, today);

        holder.tvDayNumber.setText(String.valueOf(model.calendar.get(Calendar.DAY_OF_MONTH)));

        String dayOfWeek = new java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
                .format(model.calendar.getTime());
        holder.tvDayOfWeek.setText(dayOfWeek);

        // --- ЛОГІКА КАРТОК ---

        // 1. Ставимо базовий білий фон для всіх карток (твоя квадратна картка)
        holder.dateContainer.setBackgroundResource(R.drawable.bg_date_card);
        holder.tvDayNumber.setTextColor(Color.BLACK);

        // 2. Якщо це "Сьогодні" — міняємо фон на обводку
        if (isToday) {
            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_today_outline);
            holder.tvDayNumber.setTextColor(Color.parseColor("#FF5722"));
        }

        // 3. Якщо дату вибрано — вона перекриває все помаранчевою заливкою
        if (model.isSelected) {
            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_selected);
            holder.tvDayNumber.setTextColor(Color.WHITE);
        }

        holder.itemView.setOnClickListener(v -> {
            for (DateModel d : dateList) d.isSelected = false;
            model.isSelected = true;
            notifyDataSetChanged();
            listener.onDateClick(model);
        });
    }

    @Override
    public int getItemCount() { return dateList.size(); }

    // Допоміжний метод для порівняння дат
    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    static class DateViewHolder extends RecyclerView.ViewHolder {
        TextView tvDayNumber, tvDayOfWeek;
        View dateContainer; // Контейнер для числа (це може бути FrameLayout або View)

        public DateViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDayNumber = itemView.findViewById(R.id.tvDayNumber);
            tvDayOfWeek = itemView.findViewById(R.id.tvDayOfWeek);
            dateContainer = itemView.findViewById(R.id.dateContainer);
        }
    }
}