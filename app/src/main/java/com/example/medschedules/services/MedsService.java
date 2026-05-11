package com.example.medschedules.services;

import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.local.MedWithTimes;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.models.CourseUIModel;
import com.example.medschedules.models.TimeDosage;
import com.example.medschedules.utils.Result;

import java.util.Calendar;
import java.util.List;
import java.util.function.Consumer;

public interface MedsService {

    void registerMedication(Meds med, List<TimeDosage> times, MedsRepository.RepositoryCallback<Long> callback);
        // Отримання всіх курсів ліків
    void getAllActiveCourses(MedsRepository.RepositoryCallback<List<Meds>> callback);
    void changeStatus(long historyId, String newStatus, MedsRepository.RepositoryCallback<Boolean> callback);

    void getAllCoursesForUI(MedsRepository.RepositoryCallback<List<CourseUIModel>> callback);
    void getMedicationById(int id, Consumer<Result<MedWithTimes>> callback);

    // Зберегти зміни після редагування


    void deactivateMedication(int id);

    void updateMedication(Meds med, List<TimeDosage> times, Consumer<Result<Boolean>> callback);
}