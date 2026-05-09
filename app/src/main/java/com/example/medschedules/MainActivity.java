package com.example.medschedules;

import android.app.DatePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.models.DateModel;
import com.example.medschedules.services.MedsService;
import com.example.medschedules.services.MedsServiceImpl;
import com.example.medschedules.ui.main.CalendarAdapter;
import com.example.medschedules.utils.Result;
import com.example.medschedules.viewmodels.MedsViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.example.medschedules.ui.main.MedsAdapter;
import com.example.medschedules.data.repository.MedsRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import androidx.lifecycle.ViewModelProvider;


public class MainActivity extends AppCompatActivity {
    private static final int CALENDAR_SIZE = 100001;
    private static final int CENTER_INDEX = CALENDAR_SIZE / 2; // Це буде "Сьогодні"
    private RecyclerView calendarRecyclerView, medsRecyclerView;
    private BottomNavigationView bottomNavigation;
    private FloatingActionButton fabAddMed;

    private MedsService medsService;
    private MedsAdapter medsAdapter;
    private MedsAdapter completedMedsAdapter;
    private RecyclerView rvCompletedMeds;
    private ImageView ivExpandCompleted;
    private LinearLayout layoutCompletedHeader;
    private boolean isCompletedExpanded = false;
    private CalendarAdapter calendarAdapter;

    private Calendar selectedDate = Calendar.getInstance();
    private TextView tvCurrentMonth;
    private MedsViewModel medsViewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        medsViewModel = new ViewModelProvider(this).get(MedsViewModel.class);
        medsService = new MedsServiceImpl(new MedsRepository(this));

        // Оновлений Observe: тепер передаємо довгий формат дати в адаптер
        medsViewModel.getDayHistory().observe(this, data -> {
            if (data != null) {
                List<MedWithHistory> active = new ArrayList<>();
                List<MedWithHistory> completed = new ArrayList<>();

                for (MedWithHistory m : data) {
                    if ("TAKEN".equals(m.history.status) ||
                            "REJECTED".equals(m.history.status) ||
                            "MISSED".equals(m.history.status)) {

                        completed.add(m);
                    } else {
                        active.add(m);
                    }
                }

                // ПЕРЕДАЄМО ДАТУ для розрахунку пропущених (червоний колір)
                medsAdapter.setIntakeList(active, selectedDate.getTimeInMillis());
                completedMedsAdapter.setIntakeList(completed, selectedDate.getTimeInMillis());

                layoutCompletedHeader.setVisibility(completed.isEmpty() ? View.GONE : View.VISIBLE);
            }
        });

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        initViews();
        setupBottomNavigation();
        setupCalendar();
        setupMedsList();
        createNotificationChannel();
    }

    private void initViews() {
        calendarRecyclerView = findViewById(R.id.calendarRecyclerView);
        medsRecyclerView = findViewById(R.id.medsRecyclerView);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        fabAddMed = findViewById(R.id.fabAddMed);
        ImageView ivCalendarBtn = findViewById(R.id.ivCalendarBtn);
        ivCalendarBtn.setOnClickListener(v -> showDatePicker());

        TextView tvGoToToday = findViewById(R.id.tvGoToToday);

        tvCurrentMonth = findViewById(R.id.tvCurrentMonth);
        updateHeaderDate(Calendar.getInstance());

        rvCompletedMeds = findViewById(R.id.rvCompletedMeds);
        ivExpandCompleted = findViewById(R.id.ivExpandCompleted);
        layoutCompletedHeader = findViewById(R.id.layoutCompletedHeader);

        // Натискання на Плюс — відкриваємо AddMedActivity
        fabAddMed.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddMedActivity.class);
            startActivity(intent);
        });

        tvGoToToday.setOnClickListener(v -> {
            Calendar today = Calendar.getInstance();
            scrollToDate(today);
            toggleTodayButton(today); // Ховаємо після натискання
        });

        layoutCompletedHeader.setOnClickListener(v -> {
            isCompletedExpanded = !isCompletedExpanded;
            rvCompletedMeds.setVisibility(isCompletedExpanded ? View.VISIBLE : View.GONE);
            // Анімація стрілочки
            ivExpandCompleted.animate().rotation(isCompletedExpanded ? 180 : 0).setDuration(300).start();
        });
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_main) {
                // Вже на головній
                return true;
            } else if (id == R.id.nav_courses) {
                // Тут відкриватимемо список усіх курсів
                return true;
            } else if (id == R.id.nav_settings) {
                // Налаштування
                return true;
            }
            return false;
        });
    }

    private void setupMedsList() {
        // 1. Налаштовуємо основний список (активні ліки)
        medsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        medsAdapter = new MedsAdapter(false);
        medsRecyclerView.setAdapter(medsAdapter);

        // 2. Налаштовуємо список виконаних (архів за день)
        rvCompletedMeds.setLayoutManager(new LinearLayoutManager(this));
        completedMedsAdapter = new MedsAdapter(true);
        rvCompletedMeds.setAdapter(completedMedsAdapter);

        // --- ЛОГІКА ДЛЯ ГОЛОВНОГО СПИСКУ (Тільки короткий клік) ---
        medsAdapter.setOnItemClickListener(new MedsAdapter.OnItemClickListener() {
            @Override
            public void onStatusClick(MedWithHistory item) {
                // Короткий клік: тільки підтвердження прийому (TAKEN)
                medsService.changeStatus(item.history.id, "TAKEN", result -> {
                    // Оновлення через LiveData відбудеться автоматично
                });
            }

            @Override
            public void onLongStatusClick(MedWithHistory item) {
                // ПУСТО: Довгий клік у головному списку нічого не робить,
                // щоб користувач випадково не поставив хрестик там, де не треба.
            }
        });

        // --- ЛОГІКА ДЛЯ ПОЗНАЧЕНИХ ЗАВДАНЬ (Короткий та Довгий кліки) ---
        completedMedsAdapter.setOnItemClickListener(new MedsAdapter.OnItemClickListener() {
            @Override
            public void onStatusClick(MedWithHistory item) {
                // Короткий клік: скасувати дію (повернути статус EXPECTED)
                // Ліки з анімацією вилетять назад у верхній список
                medsService.changeStatus(item.history.id, "EXPECTED", result -> {});
            }

            @Override
            public void onLongStatusClick(MedWithHistory item) {
                // Довгий клік: зміна стану між "Прийнято" та "Пропущено"
                String currentStatus = item.history.status;
                String nextStatus = "TAKEN".equals(currentStatus) ? "REJECTED" : "TAKEN";

                medsService.changeStatus(item.history.id, nextStatus, result -> {
                    // Статус зміниться прямо в нижньому списку
                });
            }
        });
    }
    private void updateSelectedDate(Calendar cal) {
        selectedDate = cal;
        updateHeaderDate(selectedDate);
        toggleTodayButton(selectedDate);

        // ПЕРЕДАЄМО ДАТУ В VIEWMODEL (замість завантаження вручну)
        medsViewModel.setDate(selectedDate.getTimeInMillis());
    }
    private void setupCalendar() {
        calendarRecyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        List<DateModel> dates = generateDates();

        calendarAdapter = new CalendarAdapter(dates, dateModel -> {
            updateSelectedDate(dateModel.calendar);
        });

        calendarRecyclerView.setAdapter(calendarAdapter);
        calendarRecyclerView.post(() -> scrollToDate(Calendar.getInstance()));
    }

    private long getStartOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private void updateHeaderDate(Calendar cal) {
        if (tvCurrentMonth != null) {
            // "d MMMM yyyy" -> "7 травня 2026"
            SimpleDateFormat sdf = new SimpleDateFormat("d MMMM yyyy", Locale.getDefault());
            tvCurrentMonth.setText(sdf.format(cal.getTime()));
        }
    }


    private List<DateModel> generateDates() {
        List<DateModel> dates = new ArrayList<>();
        Calendar refDate = Calendar.getInstance();

        // Ми просто створюємо "порожні" моделі.
        // Дату для кожної ми вирахуємо миттєво по позиції.
        for (int i = 0; i < CALENDAR_SIZE; i++) {
            Calendar current = (Calendar) refDate.clone();
            current.add(Calendar.DAY_OF_YEAR, i - CENTER_INDEX);

            boolean isToday = isSameDay(current, refDate);
            dates.add(new DateModel(current, isToday));
        }
        return dates;
    }

    private void showDatePicker() {
        DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);

            // Знаходимо цю дату в нашому списку календаря і скролимо до неї
            scrollToDate(selected);
        }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH));
        datePicker.show();
    }

    private void scrollToDate(Calendar targetDate) {
        if (calendarAdapter == null) return;

        // 1. Скидаємо час до 00:00:00 для точного розрахунку днів
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        Calendar target = (Calendar) targetDate.clone();
        target.set(Calendar.HOUR_OF_DAY, 0);
        target.set(Calendar.MINUTE, 0);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);

        // 2. Рахуємо різницю в днях
        long diffInMillis = target.getTimeInMillis() - today.getTimeInMillis();
        long diffInDays = diffInMillis / (24 * 60 * 60 * 1000);

        // 3. Наша ціль — це центр списку + різниця
        int targetPosition = CENTER_INDEX + (int) diffInDays;

        // 4. Оновлюємо виділення
        List<DateModel> dates = calendarAdapter.getDateList();
        if (targetPosition >= 0 && targetPosition < dates.size()) {
            for (DateModel d : dates) d.isSelected = false;
            dates.get(targetPosition).isSelected = true;

            selectedDate = (Calendar) target.clone();
            calendarAdapter.notifyDataSetChanged();

            // 5. Миттєвий стрибок без лагів
            calendarRecyclerView.post(() -> {
                LinearLayoutManager lm = (LinearLayoutManager) calendarRecyclerView.getLayoutManager();
                if (lm != null) {
                    // 300 пікселів — це приблизно центр екрану для горизонтального списку
                    lm.scrollToPositionWithOffset(targetPosition, 300);
                }
            });

            toggleTodayButton(selectedDate);
            updateSelectedDate(targetDate);
        }
    }
    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }


    private void toggleTodayButton(Calendar targetDate) {
        TextView tvGoToToday = findViewById(R.id.tvGoToToday);
        if (tvGoToToday == null) return;

        // Перевіряємо, чи обрана дата — це сьогодні
        if (isSameDay(targetDate, Calendar.getInstance())) {
            tvGoToToday.setVisibility(android.view.View.GONE); // Ховаємо
        } else {
            tvGoToToday.setVisibility(android.view.View.VISIBLE); // Показуємо
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String channelId = "med_channel";
            CharSequence name = "Нагадування про ліки";
            String description = "Сповіщення про час прийому препаратів";

            // IMPORTANCE_HIGH гарантує звук та появу банера (Heads-up)
            int importance = NotificationManager.IMPORTANCE_HIGH;

            Uri soundUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.sound_notification);

            NotificationChannel channel = new NotificationChannel(channelId, name, importance);
            channel.setDescription(description);

            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build();

            channel.setSound(soundUri, audioAttributes);

            // Додаткові налаштування:
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{100, 200, 300, 400, 500, 400, 300, 200, 400});

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}