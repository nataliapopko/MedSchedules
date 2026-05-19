package com.example.medschedules;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.medschedules.viewmodels.MedsViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsFragment extends Fragment {

    private MedsViewModel medsViewModel;
    private SwitchMaterial switchSound, switchVibration;
    private LinearLayout layoutProfiles;
    private TextView btnResetApp;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Інфлейтимо наш новий красивий XML з ConstraintLayout та шапкою
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        medsViewModel = new ViewModelProvider(requireActivity()).get(MedsViewModel.class);

        initViews(view);
        setupListeners();

        return view;
    }

    private void initViews(View view) {
        layoutProfiles = view.findViewById(R.id.layoutProfiles);
        switchSound = view.findViewById(R.id.switchSound);
        switchVibration = view.findViewById(R.id.switchVibration);
        btnResetApp = view.findViewById(R.id.btnResetApp);

        // В майбутньому тут можна підтягувати збережені налаштування з SharedPreferences
        switchSound.setChecked(true);
        switchVibration.setChecked(true);
    }

    private void setupListeners() {
        // Заглушка для профілів
        layoutProfiles.setOnClickListener(v -> {
            Toast.makeText(getContext(), "Керування профілями буде доступне у наступній версії", Toast.LENGTH_SHORT).show();
        });

        // Скидання застосунку з підтвердженням
        btnResetApp.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Повне скидання")
                    .setMessage("Ви впевнені, що хочете видалити всі курси ліків та історію? Цю дію неможливо скасувати.")
                    .setPositiveButton("Видалити все", (dialog, which) -> {
                        performFullReset();
                    })
                    .setNegativeButton("Скасувати", null)
                    .show();
        });

        switchSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Тут буде логіка вимкнення звуку в NotificationHelper
        });

        switchVibration.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // Тут буде логіка вимкнення вібрації
        });
    }

    private void performFullReset() {
        // Викликаємо метод, який ми щойно додали у ViewModel
        medsViewModel.resetApplication();

        // Очищаємо налаштування (звук, вібрація тощо), якщо вони там є
        requireContext().getSharedPreferences("Settings", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        Toast.makeText(getContext(), "Застосунок успішно скинуто", Toast.LENGTH_LONG).show();

        // Перезавантажуємо Activity. Це критично важливо, щоб:
        // 1. Оновити всі LiveData
        // 2. Очистити списки в MainFragment та CoursesFragment
        // 3. Повернути користувача до "чистого" стану додатка
        if (getActivity() != null) {
            getActivity().recreate();
        }
    }
}