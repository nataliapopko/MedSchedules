package com.example.medschedules.services;

import com.example.medschedules.data.entities.IntakeHistory;
import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.entities.Meds;
import com.example.medschedules.data.local.AppDatabase;
import com.example.medschedules.data.local.MedWithTimes;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.models.CourseUIModel;
import com.example.medschedules.data.local.TimeDosage; // Імпортуємо твою нову модель
import com.example.medschedules.utils.CourseFormatter;
import com.example.medschedules.utils.Result;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MedsServiceImpl implements MedsService {

    private final MedsRepository repository;

    public MedsServiceImpl(MedsRepository repository) {
        this.repository = repository;
    }

    @Override
    public void registerMedication(Meds med, List<TimeDosage> times, MedsRepository.RepositoryCallback<Long> callback) {
        // 1. Валідація
        if (med.name == null || med.name.isEmpty()) {
            callback.onComplete(new Result.Error<>(new Exception("Назва ліків не може бути порожньою")));
            return;
        }

        if (times == null || times.isEmpty()) {
            callback.onComplete(new Result.Error<>(new Exception("Додайте хоча б один час прийому")));
            return;
        }

        for (TimeDosage td : times) {
            if (td.dosage <= 0) {
                callback.onComplete(new Result.Error<>(new Exception("Доза має бути більшою за нуль")));
                return;
            }
        }

        // Передаємо список об'єктів TimeDosage далі в репозиторій
        repository.insertFullMedication(med, times, callback);
    }

    @Override
    public void getAllActiveCourses(MedsRepository.RepositoryCallback<List<Meds>> callback) {
        repository.getAllMeds(callback);
    }

    @Override
    public void changeStatus(long historyId, String newStatus, MedsRepository.RepositoryCallback<Boolean> callback) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // Якщо ми повертаємо статус на EXPECTED (скасовуємо виконання)
                if ("EXPECTED".equals(newStatus)) {
                    // 1. Отримуємо дані про цей конкретний запис історії
                    IntakeHistory historyItem = repository.getIntakeByIdSync(historyId);
                    if (historyItem != null) {
                        // 2. Отримуємо поточний актуальний розклад для цих ліків
                        List<String> currentSchedule = repository.getTimesForMedSync(historyItem.med_id);

                        // 3. Перевіряємо: чи є цей час (напр. 08:00) у новому графіку?
                        if (!currentSchedule.contains(historyItem.scheduled_time)) {
                            // Якщо часу більше нема в розкладі — просто видаляємо цей запис історії
                            repository.deleteIntakeHistoryItemSync(historyId);
                            if (callback != null) callback.onComplete(new Result.Success<>(true));
                            return;
                        }
                    }
                }

                // Якщо статус TAKEN/REJECTED або час актуальний — оновлюємо як зазвичай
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

    @Override
    public void getAllCoursesForUI(MedsRepository.RepositoryCallback<List<CourseUIModel>> callback) {
        repository.getAllMedsWithTimes(result -> {
            if (result instanceof Result.Success) {
                List<MedWithTimes> data = ((Result.Success<List<MedWithTimes>>) result).data;
                List<CourseUIModel> uiModels = new ArrayList<>();

                for (MedWithTimes item : data) {
                    // Якщо курс неактивний — пропускаємо його, щоб він зник зі списку
                    if (item.med.isActive == 0) continue;

                    List<String> timeStrings = new ArrayList<>();
                    // Тут ми можемо зібрати не тільки час, а й дози для відображення в UI
                    for (MedSchedules s : item.schedules) {
                        timeStrings.add(s.scheduled_time + " (" + s.dosage + ")");
                    }

                    String frequency = CourseFormatter.formatFrequency(
                            item.med.frequency_type,
                            item.med.days_of_week,
                            item.med.cycle_on_days != null ? item.med.cycle_on_days : 0,
                            item.med.cycle_off_days != null ? item.med.cycle_off_days : 0,
                            timeStrings
                    );

                    String info = CourseFormatter.formatAdditionalInfo(item.med);

                    uiModels.add(new CourseUIModel(
                            item.med.id,
                            item.med.name,
                            frequency,
                            info
                    ));
                }
                callback.onComplete(new Result.Success<>(uiModels));
            } else if (result instanceof Result.Error) {
                callback.onComplete(new Result.Error<>(((Result.Error<?>) result).exception));
            }
        });
    }

    @Override
    public void getMedicationById(int id, Consumer<Result<MedWithTimes>> callback) {
        repository.getMedicationById(id, result -> {
            if (callback != null) callback.accept(result);
        });
    }

    @Override
    public void updateMedication(Meds med, List<TimeDosage> times, Consumer<Result<Boolean>> callback) {
        for (TimeDosage td : times) {
            if (td.dosage <= 0) {
                if (callback != null) callback.accept(new Result.Error<>(new Exception("Доза має бути більшою за нуль")));
                return;
            }
        }

        repository.updateMedication(med, times, result -> {
            if (callback != null) callback.accept(result);
        });
    }

    @Override
    public void deactivateMedication(int id) {
        repository.deactivateMedication(id);
    }

    @Override
    public void nukeAllData(MedsRepository.RepositoryCallback<Boolean> callback) {

        repository.nukeDatabase(callback);
    }
}