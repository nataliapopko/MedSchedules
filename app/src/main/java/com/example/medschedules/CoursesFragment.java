package com.example.medschedules;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.local.MedWithTimes;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.models.CourseUIModel;
import com.example.medschedules.services.MedsService;
import com.example.medschedules.ui.main.CoursesAdapter;
import com.example.medschedules.utils.CourseFormatter;
import com.example.medschedules.utils.Result;

import java.util.ArrayList;
import java.util.List;

public class CoursesFragment extends Fragment {

    private RecyclerView rvCourses;
    private CoursesAdapter adapter;
    private MedsRepository repository;
    private MedsService medsService;
    private View layoutEmptyState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_courses, container, false);

        // Ініціалізуємо сервіс (який всередині сам створить репозиторій)
        MedsRepository repository = new MedsRepository(requireContext());
        medsService = new com.example.medschedules.services.MedsServiceImpl(repository);

        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        rvCourses = view.findViewById(R.id.rvCoursesList);

        initRecyclerView();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void initRecyclerView() {
        rvCourses.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new CoursesAdapter();
        rvCourses.setAdapter(adapter);

        // ОСЬ ЦЬОГО ТОБІ НЕ ВИСТАЧАЄ:
        adapter.setOnCourseClickListener(medId -> {
            // Створюємо інтент для відкриття AddMedActivity
            Intent intent = new Intent(requireContext(), AddMedActivity.class);

            // Передаємо ID ліків, щоб AddMedActivity зрозуміла, що це РЕДАГУВАННЯ, а не створення
            intent.putExtra("extra_med_id", medId);

            startActivity(intent);
        });
    }

    private void loadData() {
        // Викликаємо метод сервісу, який ми раніше готували
        medsService.getAllCoursesForUI(result -> {
            if (result instanceof Result.Success) {
                List<CourseUIModel> uiModels = ((Result.Success<List<CourseUIModel>>) result).data;

                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (uiModels.isEmpty()) {
                            layoutEmptyState.setVisibility(View.VISIBLE);
                            rvCourses.setVisibility(View.GONE);
                        } else {
                            layoutEmptyState.setVisibility(View.GONE);
                            rvCourses.setVisibility(View.VISIBLE);
                            adapter.setCourses(uiModels);
                        }
                    });
                }
            }
        });
    }
}