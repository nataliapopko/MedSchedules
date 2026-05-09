package com.example.medschedules.services;

import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.data.local.MedWithHistory;

import java.util.Calendar;
import java.util.List;

public interface MedsService {

    void registerMedication(Meds med, List<String> times, MedsRepository.RepositoryCallback<Long> callback);
        // Отримання всіх курсів ліків
    void getAllActiveCourses(MedsRepository.RepositoryCallback<List<Meds>> callback);
    void changeStatus(long historyId, String newStatus, MedsRepository.RepositoryCallback<Boolean> callback);
}