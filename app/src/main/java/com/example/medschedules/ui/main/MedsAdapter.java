package com.example.medschedules.ui.main;

import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.example.medschedules.R;
import com.example.medschedules.data.local.MedWithHistory;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MedsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_MED = 1;

    private List<Object> items = new ArrayList<>();
    private OnItemClickListener listener;
    private long currentSelectedDate = System.currentTimeMillis();
    private boolean isCompletedList;

    public MedsAdapter(boolean isCompletedList) {
        this.isCompletedList = isCompletedList;
    }

    public interface OnItemClickListener {
        void onStatusClick(MedWithHistory item);
        void onLongStatusClick(MedWithHistory item);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setIntakeList(List<MedWithHistory> newList, long selectedDate) {
        this.currentSelectedDate = selectedDate;
        List<Object> structuredList = prepareListWithHeaders(newList);

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return items.size(); }
            @Override public int getNewListSize() { return structuredList.size(); }
            @Override public boolean areItemsTheSame(int oldPos, int newPos) {
                Object oldItem = items.get(oldPos);
                Object newItem = structuredList.get(newPos);
                if (oldItem instanceof String && newItem instanceof String) return oldItem.equals(newItem);
                if (oldItem instanceof MedWithHistory && newItem instanceof MedWithHistory) {
                    return ((MedWithHistory) oldItem).history.id == ((MedWithHistory) newItem).history.id;
                }
                return false;
            }
            @Override public boolean areContentsTheSame(int oldPos, int newPos) {
                return items.get(oldPos).equals(structuredList.get(newPos));
            }
        });

        this.items = structuredList;
        diffResult.dispatchUpdatesTo(this);
    }

    private List<Object> prepareListWithHeaders(List<MedWithHistory> rawList) {
        List<Object> result = new ArrayList<>();
        String lastTime = "";
        for (MedWithHistory med : rawList) {
            String status = med.history.status;

            if (isCompletedList) {
                // ТЕПЕР ДОДАЄМО І MISSED СЮДИ
                if (!"TAKEN".equals(status) && !"REJECTED".equals(status) && !"MISSED".equals(status)) continue;
                result.add(med);
            } else {
                // А ТУТ ПРИБИРАЄМО ВСЕ ЗАВЕРШЕНЕ (включаючи MISSED)
                if ("TAKEN".equals(status) || "REJECTED".equals(status) || "MISSED".equals(status)) continue;

                if (!med.history.scheduled_time.equals(lastTime)) {
                    result.add(med.history.scheduled_time);
                    lastTime = med.history.scheduled_time;
                }
                result.add(med);
            }
        }
        return result;
    }

    @Override
    public int getItemViewType(int position) {
        return (items.get(position) instanceof String) ? TYPE_HEADER : TYPE_MED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_time_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_med_card, parent, false);
            return new MedViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).tvTime.setText((String) items.get(position));
        } else if (holder instanceof MedViewHolder) {
            MedWithHistory item = (MedWithHistory) items.get(position);
            MedViewHolder medHolder = (MedViewHolder) holder;

            // 1. ПЕРЕВІРКА НА МАЙБУТНЮ ДАТУ
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 23);
            today.set(Calendar.MINUTE, 59);
            today.set(Calendar.SECOND, 59);
            boolean isFuture = currentSelectedDate > today.getTimeInMillis();

            // 2. БАЗОВЕ НАЛАШТУВАННЯ ТЕКСТУ
            medHolder.tvMedName.setText(item.medName);
            String info = item.dosage + " " + item.unit;
            if (isCompletedList) info += " • " + item.history.scheduled_time;
            medHolder.tvMedInfo.setText(info);

            boolean timePassed = isPast(item.history.scheduled_time, currentSelectedDate);
            String status = item.history.status;

            // Скидання стилів (PaintFlags та кольори за замовчуванням)
            medHolder.tvMedName.setPaintFlags(medHolder.tvMedName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            medHolder.tvMedName.setTextColor(Color.BLACK);
            medHolder.tvMedInfo.setTextColor(Color.GRAY);

            // 3. ЛОГІКА ВІДОБРАЖЕННЯ СТАТУСІВ (Кольори та іконки)
            if ("TAKEN".equals(status)) {
                medHolder.statusIcon.setImageResource(R.drawable.ic_checkbox_taken);
                medHolder.tvMedName.setTextColor(Color.parseColor("#8E8E93"));
                medHolder.tvMedName.setPaintFlags(medHolder.tvMedName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else if ("REJECTED".equals(status) || "MISSED".equals(status)) {
                medHolder.statusIcon.setImageResource(R.drawable.ic_checkbox_missed);
                medHolder.tvMedName.setTextColor(Color.parseColor("#8E8E93"));
                medHolder.tvMedName.setPaintFlags(medHolder.tvMedName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else if (timePassed) {
                // Червоний колір для пропущених (минулий час або вчора/раніше)
                medHolder.tvMedName.setTextColor(Color.parseColor("#FF3B30"));
                medHolder.tvMedInfo.setTextColor(Color.parseColor("#FF3B30"));
                medHolder.statusIcon.setImageResource(R.drawable.ic_checkbox_missed_border);
            } else {
                medHolder.statusIcon.setImageResource(R.drawable.ic_checkbox_default);
            }

            // 4. БЛОКУВАННЯ КЛІКІВ ДЛЯ МАЙБУТНЬОГО
            if (isFuture) {
                medHolder.statusIcon.setAlpha(0.3f); // Напівпрозорість
                medHolder.statusIcon.setOnClickListener(null);
                medHolder.statusIcon.setOnLongClickListener(null);
            } else {
                medHolder.statusIcon.setAlpha(1.0f);

                // --- КЛІК З АНІМАЦІЄЮ ТА ЗМІНОЮ КОЛЬОРУ ---
                medHolder.statusIcon.setOnClickListener(v -> {
                    if (isCompletedList) {
                        // ПОВЕРНЕННЯ ВГОРУ (Скидання кольорів)
                        medHolder.statusIcon.setImageResource(R.drawable.ic_checkbox_default);
                        medHolder.tvMedName.setTextColor(Color.BLACK);
                        medHolder.tvMedName.setPaintFlags(medHolder.tvMedName.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                        medHolder.tvMedInfo.setTextColor(Color.GRAY);
                    } else {
                        // ПІДТВЕРДЖЕННЯ (Зміна червоного на нейтральний сірий)
                        medHolder.statusIcon.setImageResource(R.drawable.ic_checkbox_taken);
                        medHolder.tvMedName.setTextColor(Color.parseColor("#8E8E93"));
                        medHolder.tvMedName.setPaintFlags(medHolder.tvMedName.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                        medHolder.tvMedInfo.setTextColor(Color.GRAY); // Оживляємо підзаголовок
                    }

                    // Пауза, щоб користувач побачив результат
                    v.postDelayed(() -> {
                        medHolder.itemView.animate()
                                .translationX(isCompletedList ? -150f : 150f)
                                .alpha(0f)
                                .setDuration(250)
                                .withEndAction(() -> {
                                    if (listener != null) listener.onStatusClick(item);
                                    // Скидання стану для RecyclerView
                                    medHolder.itemView.setTranslationX(0f);
                                    medHolder.itemView.setAlpha(1f);
                                }).start();
                    }, 250);
                });

                medHolder.statusIcon.setOnLongClickListener(v -> {
                    // Довгий клік працює тільки в списку позначених (зміна іконки)
                    if (listener != null && isCompletedList) {
                        listener.onLongStatusClick(item);
                        return true;
                    }
                    return false;
                });
            }
        }
    }

    @Override
    public int getItemCount() { return items.size(); }

    private boolean isPast(String scheduledTime, long dateMillis) {
        try {
            Calendar now = Calendar.getInstance();
            Calendar selected = Calendar.getInstance();
            selected.setTimeInMillis(dateMillis);
            if (selected.get(Calendar.DAY_OF_YEAR) > now.get(Calendar.DAY_OF_YEAR) &&
                    selected.get(Calendar.YEAR) == now.get(Calendar.YEAR)) return false;
            if (selected.get(Calendar.DAY_OF_YEAR) < now.get(Calendar.DAY_OF_YEAR)) return true;
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm", Locale.getDefault());
            Date time = sdf.parse(scheduledTime);
            Calendar sched = Calendar.getInstance();
            sched.setTime(time);
            return (now.get(Calendar.HOUR_OF_DAY) > sched.get(Calendar.HOUR_OF_DAY)) ||
                    (now.get(Calendar.HOUR_OF_DAY) == sched.get(Calendar.HOUR_OF_DAY) &&
                            now.get(Calendar.MINUTE) > sched.get(Calendar.MINUTE));
        } catch (Exception e) { return false; }
    }

    static class MedViewHolder extends RecyclerView.ViewHolder {
        TextView tvMedName, tvMedInfo;
        ImageView statusIcon;
        MedViewHolder(View v) {
            super(v);
            tvMedName = v.findViewById(R.id.tvMedName);
            tvMedInfo = v.findViewById(R.id.tvMedInfo);
            statusIcon = v.findViewById(R.id.statusIcon);
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime;
        HeaderViewHolder(View v) {
            super(v);
            tvTime = v.findViewById(R.id.tvTimeHeader);
        }
    }
}

