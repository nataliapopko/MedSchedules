package com.example.medschedules.services;

import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.local.AppDatabase;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.utils.Result;
import java.util.List;

public class MedsServiceImpl implements MedsService {

    private final MedsRepository repository;

    public MedsServiceImpl(MedsRepository repository) {
        this.repository = repository;
    }


    @Override
    public void registerMedication(Meds med, List<String> times, MedsRepository.RepositoryCallback<Long> callback) {
        // 1. Валідація — це робота Сервісу
        if (med.name == null || med.name.isEmpty()) {
            callback.onComplete(new Result.Error<>(new Exception("Назва ліків не може бути порожньою")));
            return;
        }

        if (times == null || times.isEmpty()) {
            callback.onComplete(new Result.Error<>(new Exception("Додайте хоча б один час прийому")));
            return;
        }

        repository.insertFullMedication(med, times, callback);
    }

    @Override
    public void getAllActiveCourses(MedsRepository.RepositoryCallback<List<Meds>> callback) {
        repository.getAllMeds(callback);
    }

    @Override
    public void changeStatus(long historyId, String newStatus, MedsRepository.RepositoryCallback<Boolean> callback) {
        // Оскільки ми перейменували метод в репозиторії на updateIntakeStatusSync,
        // ми викликаємо його всередині фонового потоку екзекутора
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // ВИКЛИКАЄМО НОВУ НАЗВУ МЕТОДУ
                repository.updateIntakeStatusSync(historyId, newStatus);

                if (callback != null) {
                    callback.onComplete(new Result.Success<>(true));
                }
            } catch (Exception e) {
                if (callback != null) {
                    callback.onComplete(new Result.Error<>(e));
                }
            }
        });
    }




}