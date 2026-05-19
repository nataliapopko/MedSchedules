package com.example.medschedules;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.local.MedWithTimes;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.data.local.TimeDosage;
import com.example.medschedules.services.MedsService;
import com.example.medschedules.services.MedsServiceImpl;
import com.example.medschedules.utils.NotificationHelper;
import com.example.medschedules.utils.Result;
import com.example.medschedules.data.entities.MedSchedules;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AddMedActivity extends AppCompatActivity {

    private EditText etMedName, etDescription;
    private Spinner spinnerUnits;
    private LinearLayout scheduleContainer;
    private TextView tvStartDateLabel, tvEndDateLabel, tvCycleValue, btnAddTime;
    private CheckBox cbIsPermanent, cbEndDate, cbDaysCount;
    private NumberPicker npDaysCount;
    private View layoutDaysCount, layoutCyclic, layoutSpecificDays;
    private RadioGroup rgFrequency;

    private Calendar startDate = Calendar.getInstance();
    private Calendar endDate = Calendar.getInstance();

    // Змінні для зберігання параметрів циклу
    private int cycleWorkDays = 1;
    private int cycleRestDays = 0;
    private MedsService medsService;
    private int currentMedId = -1; // -1 означає, що ми створюємо нові ліки
    private Meds currentMed;
    private List<String> oldTimes = new ArrayList<>();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_med);

        // 1. РАДИКАЛЬНЕ РІШЕННЯ ДЛЯ XIAOMI ТА КЕРУВАННЯ СТАТУС-БАРОМ
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            getWindow().setStatusBarColor(android.graphics.Color.parseColor("#F1FF5722"));
        }

        // Дозволяємо вікну заходити під системні панелі
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        androidx.core.view.WindowInsetsControllerCompat insetsController =
                androidx.core.view.WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (insetsController != null) {
            insetsController.setAppearanceLightStatusBars(false); // Білі іконки годинника/батареї
        }

        // 2. ІНІЦІАЛІЗАЦІЯ СЕРВІСІВ
        MedsRepository repository = new MedsRepository(this);
        medsService = new MedsServiceImpl(repository);

        currentMedId = getIntent().getIntExtra("extra_med_id", -1);

        if (currentMedId != -1) {
            setupEditMode();
        }

        // 3. ІНІЦІАЛІЗАЦІЯ В'ЮШОК ТА ЛОГІКИ
        initViews();
        setupUnitsSpinner();
        setupNumberPicker();
        setupClickListeners();
        setupFrequencyLogic();

        // 4. ОПТИМАЛЬНИЙ СЛУХАЧ ВІДСТУПІВ (ЯК У МЕЙНІ)
        // Звертаємося до кореневого лайауту цієї активіті
        View activityRoot = findViewById(R.id.fragment_main_root);
        LinearLayout layoutToolbar = findViewById(R.id.layoutToolbar);
        LinearLayout addMedContainer = findViewById(R.id.addMedContainer);

        if (activityRoot != null && layoutToolbar != null && addMedContainer != null) {

            // Зберігаємо оригінальні XML падінги для внутрішнього контенту
            final int baseToolbarTop = layoutToolbar.getPaddingTop();
            final int baseToolbarLeft = layoutToolbar.getPaddingLeft();
            final int baseToolbarRight = layoutToolbar.getPaddingRight();
            final int baseToolbarBottom = layoutToolbar.getPaddingBottom();

            final int baseContainerBottom = addMedContainer.getPaddingBottom();

            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(activityRoot, (v, windowInsets) -> {
                androidx.core.graphics.Insets systemBars = windowInsets.getInsets(
                        androidx.core.view.WindowInsetsCompat.Type.systemBars()
                );

                // Захищаємо ВСЕ вікно від налізання кнопок Samsung збоку (в ландшафтному режимі)
                // Зверху і знизу ставимо 0, бо ними ми керуємо окремо для шапки та скролу
                v.setPadding(systemBars.left, 0, systemBars.right, 0);

                // Керуємо безпечним відступом для тексту шапки під статус-бар (Xiaomi фетч-бек)
                int statusBarHeight = systemBars.top > 0 ? systemBars.top : dpToPx(24);
                layoutToolbar.setPadding(
                        baseToolbarLeft,
                        baseToolbarTop + statusBarHeight,
                        baseToolbarRight,
                        baseToolbarBottom
                );

                // Захищаємо нижній контент форми від налізання нижніх кнопок навігації
                addMedContainer.setPadding(
                        addMedContainer.getPaddingLeft(),
                        addMedContainer.getPaddingTop(),
                        addMedContainer.getPaddingRight(),
                        baseContainerBottom + systemBars.bottom + dpToPx(16) // додаємо безпечні 16dp
                );

                return windowInsets;
            });
        }
    }

    // Допоміжний метод внизу класу (перед останньою дужкою })
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }

    private void initViews() {
        etMedName = findViewById(R.id.etMedName);
        etDescription = findViewById(R.id.etDescription);
        spinnerUnits = findViewById(R.id.spinnerUnits);
        scheduleContainer = findViewById(R.id.rvScheduleList);
        tvStartDateLabel = findViewById(R.id.tvStartDateLabel);
        tvEndDateLabel = findViewById(R.id.tvEndDateLabel);
        btnAddTime = findViewById(R.id.btnAddTime);

        cbIsPermanent = findViewById(R.id.cbIsPermanent);
        cbEndDate = findViewById(R.id.cbEndDate);
        cbDaysCount = findViewById(R.id.cbDaysCount);

        npDaysCount = findViewById(R.id.npDaysCount);
        layoutDaysCount = findViewById(R.id.layoutDaysCount);

        rgFrequency = findViewById(R.id.rgFrequency);
        layoutSpecificDays = findViewById(R.id.layoutSpecificDays);
        layoutCyclic = findViewById(R.id.layoutCyclic);
        tvCycleValue = findViewById(R.id.tvCycleValue);

        endDate.add(Calendar.DAY_OF_MONTH, 7);
        updateDateLabels();
    }

    private void setupEditMode() {

        TextView tvTitle = findViewById(R.id.tvToolbarTitle);
        if (tvTitle != null) tvTitle.setText("Деталі курсу");


        View btnDelete = findViewById(R.id.btnDeleteMed);
        if (btnDelete != null) {
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> showDeleteConfirmation());
        }


        medsService.getMedicationById(currentMedId, result -> {
            if (result instanceof Result.Success) {
                MedWithTimes data = ((Result.Success<MedWithTimes>) result).data;

                oldTimes.clear();
                for (MedSchedules s : data.schedules) {
                    oldTimes.add(s.scheduled_time);
                }

                runOnUiThread(() -> fillFieldsWithData(data));
            }
        });
    }

    private void fillFieldsWithData(MedWithTimes data) {
        Meds med = data.med;

        // 1. Текстові поля
        etMedName.setText(med.name);
        etDescription.setText(med.description);

        // 2. Вибір одиниць у Spinner
        boolean found = false;
        ArrayAdapter<String> adapter = (ArrayAdapter<String>) spinnerUnits.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).equals(med.unit)) {
                spinnerUnits.setSelection(i);
                found = true;
                break;
            }
        }


        // 3. Дати
        startDate.setTimeInMillis(med.start_date);
        if (med.end_date != null) {
            endDate.setTimeInMillis(med.end_date);
            cbEndDate.setChecked(true);
        } else {
            if (med.end_date != null) {
                long diff = med.end_date - med.start_date;
                int days = (int) (diff / (24 * 60 * 60 * 1000)) + 1;
                npDaysCount.setValue(days);
                cbDaysCount.setChecked(true);
            } else {
                cbIsPermanent.setChecked(true);
            }
        }
        updateDateLabels();

        // 4. Частота
        if ("DAILY".equals(med.frequency_type)) {
            rgFrequency.check(R.id.rbDaily);
        } else if ("DAYS_OF_WEEK".equals(med.frequency_type)) {
            rgFrequency.check(R.id.rbSpecificDays);
            setupSelectedDays(med.days_of_week);
        } else if ("CYCLIC".equals(med.frequency_type)) {
            rgFrequency.check(R.id.rbCyclic);
            this.cycleWorkDays = med.cycle_on_days;
            this.cycleRestDays = med.cycle_off_days;
            tvCycleValue.setText(cycleWorkDays + " прийом, " + cycleRestDays + " перерва");
        }

        // 5. Години прийому
        scheduleContainer.removeAllViews();
        for (MedSchedules s : data.schedules) {
            addTimeRow(s.scheduled_time, s.dosage);
        }
    }

    // Допоміжний метод для чекбоксів днів тижня
    private void setupSelectedDays(String daysString) {
        if (daysString == null) return;
        int[][] dayMapping = {
                {R.id.cbMon, 2}, {R.id.cbTue, 3}, {R.id.cbWed, 4},
                {R.id.cbThu, 5}, {R.id.cbFri, 6}, {R.id.cbSat, 7}, {R.id.cbSun, 1}
        };
        for (int[] pair : dayMapping) {
            CheckBox cb = findViewById(pair[0]);
            if (cb != null) cb.setChecked(daysString.contains(String.valueOf(pair[1])));
        }
    }

    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Видалити курс?")
                .setMessage("Ви впевнені? Це скасує всі нагадування.")
                .setPositiveButton("Так", (dialog, which) -> {
                    // Видаляємо аларми перед видаленням з БД
                    NotificationHelper.cancelMultipleAlarms(this, (long)currentMedId, oldTimes);
                    medsService.deactivateMedication(currentMedId);
                    finish();
                })
                .setNegativeButton("Ні", null)
                .show();
    }

    private void setupFrequencyLogic() {
        rgFrequency.setOnCheckedChangeListener((group, checkedId) -> {
            layoutSpecificDays.setVisibility(checkedId == R.id.rbSpecificDays ? View.VISIBLE : View.GONE);
            layoutCyclic.setVisibility(checkedId == R.id.rbCyclic ? View.VISIBLE : View.GONE);
        });
    }

    private void setupUnitsSpinner() {
        String[] units = {"таблетка(и)", "капсула(и)", "мл", "мг", "крапля(і)", "пакет(и)", "од.", "ч.л.", "ст.л."};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, units);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerUnits.setAdapter(adapter);

        spinnerUnits.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedUnit = units[position];
                for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
                    View row = scheduleContainer.getChildAt(i);
                    TextView tvUnitLabel = row.findViewById(R.id.tvUnitLabel);
                    if (tvUnitLabel != null) tvUnitLabel.setText(selectedUnit);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupNumberPicker() {
        npDaysCount.setMinValue(1);
        npDaysCount.setMaxValue(365);
        npDaysCount.setValue(10);
    }

    private void setupClickListeners() {
        btnAddTime.setOnClickListener(v -> showTimePicker());
        tvStartDateLabel.setOnClickListener(v -> showDatePicker(true));
        tvEndDateLabel.setOnClickListener(v -> {
            if (cbEndDate.isChecked()) showDatePicker(false);
        });

        layoutCyclic.setOnClickListener(v -> showCyclePickerDialog());

        CompoundButton.OnCheckedChangeListener exclusiveListener = (buttonView, isChecked) -> {
            if (isChecked) {
                if (buttonView != cbIsPermanent) cbIsPermanent.setChecked(false);
                if (buttonView != cbEndDate) cbEndDate.setChecked(false);
                if (buttonView != cbDaysCount) cbDaysCount.setChecked(false);
            }
            updateDurationVisibility();
        };

        cbIsPermanent.setOnCheckedChangeListener(exclusiveListener);
        cbEndDate.setOnCheckedChangeListener(exclusiveListener);
        cbDaysCount.setOnCheckedChangeListener(exclusiveListener);

        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> performSave());
    }
    private String getSelectedDaysString() {
        List<String> selectedDays = new ArrayList<>();

        // Створюємо мапу: ID чекбокса -> Константа Calendar
        // Calendar.MONDAY = 2, ..., Calendar.SUNDAY = 1
        int[][] dayMapping = {
                {R.id.cbMon, 2}, {R.id.cbTue, 3}, {R.id.cbWed, 4},
                {R.id.cbThu, 5}, {R.id.cbFri, 6}, {R.id.cbSat, 7}, {R.id.cbSun, 1}
        };

        for (int[] pair : dayMapping) {
            CheckBox cb = findViewById(pair[0]);
            if (cb != null && cb.isChecked()) {
                selectedDays.add(String.valueOf(pair[1]));
            }
        }

        return android.text.TextUtils.join(",", selectedDays);
    }

    private void performSave() {
        if (!NotificationHelper.checkAllPermissions(this)) {
            return;
        }

        String name = etMedName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Введіть назву ліків", Toast.LENGTH_SHORT).show();
            return;
        }

        Meds med = new Meds();
        if (currentMedId != -1) {
            med.id = currentMedId;
        }

        // 1. Збираємо дані для сутності Meds
        med.name = name;
        med.description = etDescription.getText().toString();
        med.unit = spinnerUnits.getSelectedItem().toString();
        med.start_date = startDate.getTimeInMillis();

        if (cbIsPermanent.isChecked()) {
            med.end_date = null;
        } else if (cbEndDate.isChecked()) {
            med.end_date = endDate.getTimeInMillis();
        } else if (cbDaysCount.isChecked()) {
            Calendar c = (Calendar) startDate.clone();
            c.add(Calendar.DAY_OF_MONTH, npDaysCount.getValue() - 1);
            med.end_date = c.getTimeInMillis();
        }

        // ЧАСТОТА
        int checkedId = rgFrequency.getCheckedRadioButtonId();
        if (checkedId == R.id.rbDaily) {
            med.frequency_type = "DAILY";
        } else if (checkedId == R.id.rbSpecificDays) {
            med.frequency_type = "DAYS_OF_WEEK";
            med.days_of_week = getSelectedDaysString();
        } else if (checkedId == R.id.rbCyclic) {
            med.frequency_type = "CYCLIC";
            med.cycle_on_days = cycleWorkDays;
            med.cycle_off_days = cycleRestDays;
        }

        // 2. Збираємо список годин
        List<TimeDosage> selectedTimes = new ArrayList<>();
        for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
            View row = scheduleContainer.getChildAt(i);
            TextView tvTime = row.findViewById(R.id.tvTime);
            EditText etDosage = row.findViewById(R.id.etDosageValue); // Поле дози

            String time = tvTime.getText().toString();
            double dose = 1.0;
            try {
                if (etDosage != null) {
                    dose = Double.parseDouble(etDosage.getText().toString());
                }
            } catch (Exception e) { dose = 1.0; }

            selectedTimes.add(new TimeDosage(time, dose));
        }

        if (selectedTimes.isEmpty()) {
            Toast.makeText(this, "Додайте час прийому", Toast.LENGTH_SHORT).show();
            return;
        }



        if (currentMedId != -1) {
            // ОНОВЛЕННЯ
            medsService.updateMedication(med, selectedTimes, result -> {
                runOnUiThread(() -> {
                    if (result instanceof Result.Success) {
                        NotificationHelper.cancelMultipleAlarms(this, (long)currentMedId, oldTimes);
                        for (TimeDosage td : selectedTimes) {
                            NotificationHelper.setAlarm(this, td.time, med.name, med.description, (long)currentMedId);
                        }
                        Toast.makeText(this, "Зміни збережено", Toast.LENGTH_SHORT).show();
                        finish();
                    } else if (result instanceof Result.Error) {
                        // Виводимо текст помилки з сервісу (наприклад, "Доза має бути більшою за нуль")
                        String errorMsg = ((Result.Error<?>) result).exception.getMessage();
                        Toast.makeText(this, errorMsg != null ? errorMsg : "Помилка при оновленні", Toast.LENGTH_LONG).show();
                    }
                });
            });
        } else {
            // СТВОРЕННЯ
            medsService.registerMedication(med, selectedTimes, result -> {
                runOnUiThread(() -> {
                    if (result instanceof Result.Success) {
                        long generatedId = ((Result.Success<Long>) result).data;
                        for (TimeDosage td : selectedTimes) {
                            NotificationHelper.setAlarm(this, td.time, med.name, med.description, generatedId);
                        }
                        Toast.makeText(this, "Ліки додано!", Toast.LENGTH_SHORT).show();
                        finish();
                    } else if (result instanceof Result.Error) {
                        // Виводимо текст помилки з сервісу
                        String errorMsg = ((Result.Error<?>) result).exception.getMessage();
                        Toast.makeText(this, errorMsg != null ? errorMsg : "Помилка при збереженні", Toast.LENGTH_LONG).show();
                    }
                });
            });
        }
    }

    private void updateDurationVisibility() {
        tvEndDateLabel.setVisibility(cbEndDate.isChecked() ? View.VISIBLE : View.INVISIBLE);
        layoutDaysCount.setVisibility(cbDaysCount.isChecked() ? View.VISIBLE : View.GONE);
    }

    private void updateDateLabels() {
        String format = "dd.MM.yyyy";
        android.text.format.DateFormat df = new android.text.format.DateFormat();

        if (endDate.before(startDate) && cbEndDate.isChecked()) {
            endDate.setTimeInMillis(startDate.getTimeInMillis());
        }

        tvStartDateLabel.setText("Дата початку: " + df.format(format, startDate));
        tvEndDateLabel.setText(df.format(format, endDate).toString());
    }

    private void showDatePicker(boolean isStartDate) {
        Calendar calendarToSet = isStartDate ? startDate : endDate;
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            calendarToSet.set(Calendar.YEAR, year);
            calendarToSet.set(Calendar.MONTH, month);
            calendarToSet.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            updateDateLabels();
        }, calendarToSet.get(Calendar.YEAR), calendarToSet.get(Calendar.MONTH), calendarToSet.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            addTimeRow(String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute));
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void addTimeRow(String time, double dosage) {
        for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
            View row = scheduleContainer.getChildAt(i);
            TextView existingTime = row.findViewById(R.id.tvTime);
            if (existingTime != null && existingTime.getText().toString().equals(time)) {
                Toast.makeText(this, "Цей час уже додано", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        View rowView = LayoutInflater.from(this).inflate(R.layout.item_schedule_row, null);
        TextView tvTime = rowView.findViewById(R.id.tvTime);
        EditText etDosage = rowView.findViewById(R.id.etDosageValue); // ВАЖЛИВО: перевір ID у своєму XML

        tvTime.setText(time);
        if (etDosage != null) {
            etDosage.setText(String.valueOf(dosage)); // Ставимо дозу (напр. 1.0)
        }

        ((TextView) rowView.findViewById(R.id.tvUnitLabel)).setText(spinnerUnits.getSelectedItem().toString());

        View layoutTimePicker = rowView.findViewById(R.id.layoutTimePicker);
        if (layoutTimePicker != null) {
            layoutTimePicker.setOnClickListener(v -> {
                // Отримуємо поточний час із TextView для ініціалізації пікера
                String currentTime = tvTime.getText().toString();
                String[] parts = currentTime.split(":");
                int hour = Integer.parseInt(parts[0]);
                int minute = Integer.parseInt(parts[1]);

                new TimePickerDialog(this, (view, hourOfDay, selectedMinute) -> {
                    String newTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, selectedMinute);

                    // Перевіряємо, чи не існує вже такий час в інших рядках (крім поточного)
                    for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
                        View row = scheduleContainer.getChildAt(i);
                        TextView checkTime = row.findViewById(R.id.tvTime);
                        if (row != rowView && checkTime != null && checkTime.getText().toString().equals(newTime)) {
                            Toast.makeText(this, "Цей час уже є у списку", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }

                    tvTime.setText(newTime);
                    sortScheduleRows(); // Пересортовуємо після зміни часу
                }, hour, minute, true).show();
            });
        }

        rowView.findViewById(R.id.btnRemoveTime).setOnClickListener(v -> {
            scheduleContainer.removeView(rowView);
            sortScheduleRows();
        });

        scheduleContainer.addView(rowView);
        sortScheduleRows();
    }

    private void addTimeRow(String time) {
        addTimeRow(time, 1.0);
    }

    private void sortScheduleRows() {
        List<View> views = new ArrayList<>();
        for (int i = 0; i < scheduleContainer.getChildCount(); i++) {
            views.add(scheduleContainer.getChildAt(i));
        }

        Collections.sort(views, (v1, v2) -> {
            String t1 = ((TextView) v1.findViewById(R.id.tvTime)).getText().toString();
            String t2 = ((TextView) v2.findViewById(R.id.tvTime)).getText().toString();
            return t1.compareTo(t2);
        });

        scheduleContainer.removeAllViews();
        for (View v : views) scheduleContainer.addView(v);
    }

    private void showCyclePickerDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_cycle_picker, null);
        NumberPicker npWork = view.findViewById(R.id.npWorkDays);
        NumberPicker npRest = view.findViewById(R.id.npRestDays);

        npWork.setMinValue(1); npWork.setMaxValue(365); npWork.setValue(cycleWorkDays);
        npRest.setMinValue(0); npRest.setMaxValue(365); npRest.setValue(cycleRestDays);

        new AlertDialog.Builder(this)
                .setTitle("Налаштування циклу")
                .setView(view)
                .setPositiveButton("ОК", (dialog, which) -> {
                    cycleWorkDays = npWork.getValue();
                    cycleRestDays = npRest.getValue();
                    String cycleText = cycleWorkDays + " прийом, " + cycleRestDays + " перерва";
                    if (tvCycleValue != null) tvCycleValue.setText(cycleText);
                })
                .setNegativeButton("Скасувати", null)
                .show();
    }
}