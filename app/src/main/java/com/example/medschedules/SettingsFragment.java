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


//<?xml version="1.0" encoding="utf-8"?>
//<androidx.constraintlayout.widget.ConstraintLayout
//xmlns:android="http://schemas.android.com/apk/res/android"
//xmlns:app="http://schemas.android.com/apk/res-auto"
//android:layout_width="match_parent"
//android:layout_height="match_parent">
//
//<androidx.fragment.app.FragmentContainerView
//android:id="@+id/fragment_container"
//android:layout_width="match_parent"
//android:layout_height="0dp"
//app:layout_constraintTop_toTopOf="parent"
//app:layout_constraintBottom_toTopOf="@id/bottomNavigation" />
//
//<com.google.android.material.bottomnavigation.BottomNavigationView
//android:id="@+id/bottomNavigation"
//android:layout_width="match_parent"
//android:layout_height="84dp"
//app:layout_constraintBottom_toBottomOf="parent"
//app:menu="@menu/bottom_nav_menu"
//app:labelVisibilityMode="labeled" />
//
//</androidx.constraintlayout.widget.ConstraintLayout>



//<?xml version="1.0" encoding="utf-8"?>
//<androidx.constraintlayout.widget.ConstraintLayout
//xmlns:android="http://schemas.android.com/apk/res/android"
//xmlns:app="http://schemas.android.com/apk/res-auto"
//android:layout_width="match_parent"
//android:layout_height="match_parent"
//android:background="#FAFAFA">
//
//    <LinearLayout
//android:id="@+id/headerContainer"
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:background="#FFAB91"
//android:orientation="vertical"
//android:padding="8dp"
//app:layout_constraintTop_toTopOf="parent">
//
//        <RelativeLayout
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:padding="8dp">
//            <TextView
//android:id="@+id/tvCurrentMonth"
//android:layout_width="wrap_content"
//android:layout_height="wrap_content"
//android:text="May 24"
//android:textSize="24sp"
//android:textStyle="bold"
//android:textColor="@android:color/black" />
//            <ImageView
//android:id="@+id/ivCalendarBtn"
//android:layout_width="32dp"
//android:layout_height="32dp"
//android:layout_alignParentEnd="true"
//android:src="@drawable/calendar_picker"
//android:background="?attr/selectableItemBackgroundBorderless" />
//        </RelativeLayout>
//    </LinearLayout>
//
//    <androidx.recyclerview.widget.RecyclerView
//android:id="@+id/calendarRecyclerView"
//android:layout_width="match_parent"
//android:layout_height="85dp"
//app:layout_constraintTop_toBottomOf="@id/headerContainer" />
//
//    <androidx.core.widget.NestedScrollView
//android:layout_width="match_parent"
//android:layout_height="0dp"
//android:fillViewport="true"
//app:layout_constraintTop_toBottomOf="@id/calendarRecyclerView"
//app:layout_constraintBottom_toBottomOf="parent">
//
//        <LinearLayout
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:orientation="vertical"
//android:animateLayoutChanges="true">
//
//            <TextView
//android:id="@+id/tvGoToToday"
//android:layout_width="wrap_content"
//android:layout_height="wrap_content"
//android:layout_gravity="center"
//android:text="Повернутися на Сьогодні"
//android:visibility="gone"
//android:padding="12dp"
//android:textColor="@color/ic_launcher_background"/>
//
//            <LinearLayout
//android:id="@+id/layoutEmptyState"
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:orientation="vertical"
//android:gravity="center"
//android:padding="40dp"
//android:visibility="gone">
//                <TextView
//android:layout_width="wrap_content"
//android:layout_height="wrap_content"
//android:text="На цей день ліків не заплановано.\nДодайте ліки"
//android:textAlignment="center"
//android:textSize="16sp"
//android:textColor="#9E9E9E" />
//                <TextView
//android:layout_width="wrap_content"
//android:layout_height="wrap_content"
//android:text="↓"
//android:textSize="32sp"
//android:textColor="#FF5722"
//android:layout_marginTop="10dp" />
//            </LinearLayout>
//
//            <LinearLayout
//android:id="@+id/layoutAllDone"
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:orientation="vertical"
//android:gravity="center"
//android:padding="40dp"
//android:visibility="gone">
//                <ImageView
//android:layout_width="64dp"
//android:layout_height="64dp"
//android:src="@drawable/check"
//app:tint="#4CAF50" />
//                <TextView
//android:layout_width="wrap_content"
//android:layout_height="wrap_content"
//android:text="Ви виконали усі завдання!"
//android:textSize="18sp"
//android:textStyle="bold"
//android:textColor="#4CAF50"
//android:layout_marginTop="8dp" />
//            </LinearLayout>
//
//
//
//            <androidx.recyclerview.widget.RecyclerView
//android:id="@+id/medsRecyclerView"
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:nestedScrollingEnabled="false" />
//
//            <LinearLayout
//android:id="@+id/layoutCompletedHeader"
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:orientation="horizontal"
//android:padding="16dp"
//android:background="?attr/selectableItemBackground">
//                <TextView
//android:layout_width="0dp"
//android:layout_height="wrap_content"
//android:layout_weight="1"
//android:text="Завершені прийоми"
//android:textColor="#757575"
//android:textStyle="bold" />
//                <ImageView
//android:id="@+id/ivExpandCompleted"
//android:layout_width="24dp"
//android:layout_height="24dp"
//android:src="@drawable/ic_arrow_down" />
//            </LinearLayout>
//
//            <androidx.recyclerview.widget.RecyclerView
//android:id="@+id/rvCompletedMeds"
//android:layout_width="match_parent"
//android:layout_height="wrap_content"
//android:visibility="gone"
//android:nestedScrollingEnabled="false" />
//
//        </LinearLayout>
//    </androidx.core.widget.NestedScrollView>
//
//    <com.google.android.material.floatingactionbutton.FloatingActionButton
//android:id="@+id/fabAddMed"
//android:layout_width="wrap_content"
//android:layout_height="wrap_content"
//android:layout_marginBottom="24dp"
//app:backgroundTint="#FF5722"
//app:layout_constraintBottom_toBottomOf="parent"
//app:layout_constraintEnd_toEndOf="parent"
//app:layout_constraintStart_toStartOf="parent"
//android:src="@android:drawable/ic_input_add" />
//
//</androidx.constraintlayout.widget.ConstraintLayout>