package com.example.medschedules.ui.main;

import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.R;
import com.example.medschedules.models.DateModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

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

    public List<DateModel> getDateList() {
        List<DateModel> mockList = new ArrayList<>();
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
        // Отримуємо контекст на самому початку методу
        Context context = holder.itemView.getContext();

        Calendar currentCal = Calendar.getInstance();
        currentCal.add(Calendar.DAY_OF_YEAR, position - centerIndex);

        Calendar today = Calendar.getInstance();
        boolean isToday = isSameDay(currentCal, today);
        boolean isSelected = (position == selectedPosition);

        holder.tvDayNumber.setText(String.valueOf(currentCal.get(Calendar.DAY_OF_MONTH)));

        String dayOfWeek = new SimpleDateFormat("EEE", Locale.getDefault()).format(currentCal.getTime());
        holder.tvDayOfWeek.setText(dayOfWeek);

        // --- ЛОГІКА СТИЛІВ КАРТОК (БЕЗ ПОМИЛОК КОМПІЛЯТОРА) ---

        // 1. Ставимо базовий фон для картки дат
        holder.dateContainer.setBackgroundResource(R.drawable.bg_date_card);

// Безпечно шукаємо ID атрибута colorOnSurface у твоєму проекті
        int colorAttrId = context.getResources().getIdentifier("colorOnSurface", "attr", context.getPackageName());

        int defaultCardTextColor;
        if (colorAttrId != 0) {
            // Якщо знайшли атрибут, дістаємо його колір з поточної теми
            TypedValue typedValueColor = new TypedValue();
            context.getTheme().resolveAttribute(colorAttrId, typedValueColor, true);
            defaultCardTextColor = typedValueColor.data;
        } else {
            // Запасний варіант (фулбек) на випадок будь-якої містики — просто сірий колір
            defaultCardTextColor = android.graphics.Color.GRAY;
        }

// Фарбуємо число і день тижня
        holder.tvDayNumber.setTextColor(defaultCardTextColor);
        holder.tvDayOfWeek.setTextColor(defaultCardTextColor);

        // 2. Якщо це "Сьогодні" — міняємо фон на обводку, а число робимо помаранчевим
        if (isToday) {
            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_today_outline);
            holder.tvDayNumber.setTextColor(Color.parseColor("#FF5722"));
        }

        // 3. Якщо дату вибрано — вона стає помаранчевою, а текст — контрастним білим
        if (isSelected) {
            holder.dateContainer.setBackgroundResource(R.drawable.bg_date_selected);
            holder.tvDayNumber.setTextColor(Color.WHITE);
        }

        // Клік по дню вручну
        holder.itemView.setOnClickListener(v -> {
            int currentPosition = holder.getAdapterPosition();
            if (currentPosition == RecyclerView.NO_POSITION) return;

            // Викликаємо метод для зміни фокусу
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