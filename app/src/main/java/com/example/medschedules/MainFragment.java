package com.example.medschedules;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.models.DateModel;
import com.example.medschedules.services.MedsService;
import com.example.medschedules.services.MedsServiceImpl;
import com.example.medschedules.ui.main.CalendarAdapter;
import com.example.medschedules.ui.main.MedsAdapter;
import com.example.medschedules.viewmodels.MedsViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainFragment extends Fragment {

    private static final int CALENDAR_SIZE = 100001;
    private static final int CENTER_INDEX = CALENDAR_SIZE / 2;
    private RecyclerView calendarRecyclerView, medsRecyclerView, rvCompletedMeds;
    private MedsService medsService;
    private MedsAdapter medsAdapter, completedMedsAdapter;
    private ImageView ivExpandCompleted;
    private LinearLayout layoutCompletedHeader, headerContainer;
    private TextView tvCurrentMonth, tvGoToToday;
    private CalendarAdapter calendarAdapter;
    private MedsViewModel medsViewModel;

    private Calendar selectedDate = Calendar.getInstance();
    private boolean isCompletedExpanded = false;
    private View layoutEmptyState;
    private View layoutAllDone;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_main, container, false);

        // Ініціалізація сервісів
        medsViewModel = new ViewModelProvider(requireActivity()).get(MedsViewModel.class);
        medsService = new MedsServiceImpl(new MedsRepository(requireContext()));

        initViews(view);
        setupMedsList();
        setupCalendar();
        observeData();
        setupSystemInsets();

        return view;
    }

    private void initViews(View view) {
        calendarRecyclerView = view.findViewById(R.id.calendarRecyclerView);
        medsRecyclerView = view.findViewById(R.id.medsRecyclerView);
        rvCompletedMeds = view.findViewById(R.id.rvCompletedMeds);
        ivExpandCompleted = view.findViewById(R.id.ivExpandCompleted);
        layoutCompletedHeader = view.findViewById(R.id.layoutCompletedHeader);
        tvCurrentMonth = view.findViewById(R.id.tvCurrentMonth);
        tvGoToToday = view.findViewById(R.id.tvGoToToday);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        layoutAllDone = view.findViewById(R.id.layoutAllDone);
        headerContainer = view.findViewById(R.id.headerContainer);

        view.findViewById(R.id.ivCalendarBtn).setOnClickListener(v -> showDatePicker());

        FloatingActionButton fabAddMed = view.findViewById(R.id.fabAddMed);
        fabAddMed.setOnClickListener(v -> {
            startActivity(new Intent(getContext(), AddMedActivity.class));
        });

        tvGoToToday.setOnClickListener(v -> {
            Calendar today = Calendar.getInstance();
            scrollToDate(today);
            toggleTodayButton(today);
        });

        layoutCompletedHeader.setOnClickListener(v -> {
            isCompletedExpanded = !isCompletedExpanded;
            rvCompletedMeds.setVisibility(isCompletedExpanded ? View.VISIBLE : View.GONE);
            ivExpandCompleted.animate().rotation(isCompletedExpanded ? 180 : 0).setDuration(300).start();
        });

        updateHeaderDate(Calendar.getInstance());
    }

    private void setupSystemInsets() {
        if (headerContainer != null) {
            // Зберігаємо початковий падінг, який був прописаний в XML
            final int basePaddingTop = headerContainer.getPaddingTop();
            final int basePaddingLeft = headerContainer.getPaddingLeft();
            final int basePaddingRight = headerContainer.getPaddingRight();
            final int basePaddingBottom = headerContainer.getPaddingBottom();

            ViewCompat.setOnApplyWindowInsetsListener(headerContainer, (v, windowInsets) -> {
                // Отримуємо розміри системних панелей (статус-бару, чубчиків, вирізів під камеру)
                Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());

                // Додаємо висоту статус-бару (systemBars.top) до базового верхнього відступу
                v.setPadding(
                        basePaddingLeft,
                        basePaddingTop + systemBars.top,
                        basePaddingRight,
                        basePaddingBottom
                );
                return windowInsets;
            });
        }
    }

    private void observeData() {
        medsViewModel.getDayHistory().observe(getViewLifecycleOwner(), data -> {
            if (data != null) {
                List<MedWithHistory> active = new ArrayList<>();
                List<MedWithHistory> completed = new ArrayList<>();

                for (MedWithHistory m : data) {
                    if ("TAKEN".equals(m.history.status) || "REJECTED".equals(m.history.status) || "MISSED".equals(m.history.status)) {
                        completed.add(m);
                    } else {
                        active.add(m);
                    }
                }

                medsAdapter.setIntakeList(active, selectedDate.getTimeInMillis());
                completedMedsAdapter.setIntakeList(completed, selectedDate.getTimeInMillis());
                layoutCompletedHeader.setVisibility(completed.isEmpty() ? View.GONE : View.VISIBLE);

                updatePlaceholders(active.size(), completed.size());
            }
        });
    }

    private void updatePlaceholders(int pendingCount, int completedCount) {
        if (layoutEmptyState == null || layoutAllDone == null) return;

        if (pendingCount > 0) {
            // Є що приймати: ховаємо всі написи, показуємо список
            layoutEmptyState.setVisibility(View.GONE);
            layoutAllDone.setVisibility(View.GONE);
            medsRecyclerView.setVisibility(View.VISIBLE);
        }
        else if (completedCount > 0) {
            // Активних немає, але в "Завершених" щось є -> "Все виконано"
            layoutEmptyState.setVisibility(View.GONE);
            layoutAllDone.setVisibility(View.VISIBLE);
            medsRecyclerView.setVisibility(View.GONE);
        }
        else {
            // Взагалі порожньо на цей день
            layoutEmptyState.setVisibility(View.VISIBLE);
            layoutAllDone.setVisibility(View.GONE);
            medsRecyclerView.setVisibility(View.GONE);
        }
    }

    private void setupMedsList() {
        medsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        medsAdapter = new MedsAdapter(false);
        medsRecyclerView.setAdapter(medsAdapter);

        rvCompletedMeds.setLayoutManager(new LinearLayoutManager(getContext()));
        completedMedsAdapter = new MedsAdapter(true);
        rvCompletedMeds.setAdapter(completedMedsAdapter);

        medsAdapter.setOnItemClickListener(new MedsAdapter.OnItemClickListener() {
            @Override
            public void onStatusClick(MedWithHistory item) {
                medsService.changeStatus(item.history.id, "TAKEN", result -> {});
            }
            @Override public void onLongStatusClick(MedWithHistory item) {}
        });

        completedMedsAdapter.setOnItemClickListener(new MedsAdapter.OnItemClickListener() {
            @Override
            public void onStatusClick(MedWithHistory item) {
                medsService.changeStatus(item.history.id, "EXPECTED", result -> {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            medsViewModel.setDate(selectedDate.getTimeInMillis());
                        });
                    }
                });
            }
            @Override
            public void onLongStatusClick(MedWithHistory item) {
                String nextStatus = "TAKEN".equals(item.history.status) ? "REJECTED" : "TAKEN";
                medsService.changeStatus(item.history.id, nextStatus, result -> {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> medsViewModel.setDate(selectedDate.getTimeInMillis()));
                    }
                });
            }
        });
    }

//    private void setupCalendar() {
//        calendarRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
//        List<DateModel> dates = generateDates();
//        calendarAdapter = new CalendarAdapter(dates, dateModel -> updateSelectedDate(dateModel.calendar));
//        calendarRecyclerView.setAdapter(calendarAdapter);
//        calendarRecyclerView.post(() -> scrollToDate(Calendar.getInstance()));
//    }

    private void setupCalendar() {
        calendarRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));

        // Передаємо в адаптер NULL замість списку, бо адаптер тепер сам рахуватиме дати за позицією індексу
        calendarAdapter = new CalendarAdapter(null, dateModel -> updateSelectedDate(dateModel.calendar));

        // Передаємо адаптеру загальну кількість елементів
        calendarAdapter.setCustomItemCount(CALENDAR_SIZE);

        calendarRecyclerView.setAdapter(calendarAdapter);
        calendarRecyclerView.post(() -> scrollToDate(Calendar.getInstance()));
    }

    private void updateSelectedDate(Calendar cal) {
        selectedDate = cal;
        updateHeaderDate(selectedDate);
        toggleTodayButton(selectedDate);
        medsViewModel.setDate(selectedDate.getTimeInMillis());
    }

//    private void scrollToDate(Calendar targetDate) {
//        if (calendarAdapter == null) return;
//        Calendar today = Calendar.getInstance();
//        resetTime(today);
//        Calendar target = (Calendar) targetDate.clone();
//        resetTime(target);
//
//        long diffInDays = (target.getTimeInMillis() - today.getTimeInMillis()) / (24 * 60 * 60 * 1000);
//        int targetPosition = CENTER_INDEX + (int) diffInDays;
//
//        List<DateModel> dates = calendarAdapter.getDateList();
//        if (targetPosition >= 0 && targetPosition < dates.size()) {
//            for (DateModel d : dates) d.isSelected = false;
//            dates.get(targetPosition).isSelected = true;
//            selectedDate = (Calendar) target.clone();
//            calendarAdapter.notifyDataSetChanged();
//            calendarRecyclerView.post(() -> {
//                LinearLayoutManager lm = (LinearLayoutManager) calendarRecyclerView.getLayoutManager();
//                if (lm != null) lm.scrollToPositionWithOffset(targetPosition, 300);
//            });
//            updateSelectedDate(targetDate);
//        }
//    }


    private void scrollToDate(Calendar targetDate) {
        if (calendarAdapter == null) return;
        Calendar today = Calendar.getInstance();
        resetTime(today);
        Calendar target = (Calendar) targetDate.clone();
        resetTime(target);

        // Рахуємо різницю в днях
        long diffInDays = (target.getTimeInMillis() - today.getTimeInMillis()) / (24 * 60 * 60 * 1000);
        int targetPosition = CENTER_INDEX + (int) diffInDays;

        // Перевіряємо, чи позиція в межах нашого "нескінченного" розміру
        if (targetPosition >= 0 && targetPosition < CALENDAR_SIZE) {
            selectedDate = (Calendar) target.clone();

            calendarAdapter.setSelectedPosition(targetPosition);

            // Просто кажемо адаптеру прокрутитися до цієї позиції
            calendarRecyclerView.post(() -> {
                LinearLayoutManager lm = (LinearLayoutManager) calendarRecyclerView.getLayoutManager();
                if (lm != null) {
                    lm.scrollToPositionWithOffset(targetPosition, 300);
                }
            });

            // Оновлюємо заголовок, кнопку "Сьогодні" та завантажуємо ліки з ViewModel
            updateSelectedDate(targetDate);
        }
    }

    private void resetTime(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    private void updateHeaderDate(Calendar cal) {
        if (tvCurrentMonth != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("d MMMM yyyy", Locale.getDefault());
            tvCurrentMonth.setText(sdf.format(cal.getTime()));
        }
    }

//    private List<DateModel> generateDates() {
//        List<DateModel> dates = new ArrayList<>();
//        Calendar refDate = Calendar.getInstance();
//        for (int i = 0; i < CALENDAR_SIZE; i++) {
//            Calendar current = (Calendar) refDate.clone();
//            current.add(Calendar.DAY_OF_YEAR, i - CENTER_INDEX);
//            dates.add(new DateModel(current, isSameDay(current, refDate)));
//        }
//        return dates;
//    }

    private void showDatePicker() {
        new DatePickerDialog(requireContext(), (view, year, month, day) -> {
            Calendar s = Calendar.getInstance();
            s.set(year, month, day);
            scrollToDate(s);
        }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show();
    }

    private boolean isSameDay(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) && c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    private void toggleTodayButton(Calendar targetDate) {
        if (tvGoToToday != null) {
            tvGoToToday.setVisibility(isSameDay(targetDate, Calendar.getInstance()) ? View.GONE : View.VISIBLE);
        }
    }


}