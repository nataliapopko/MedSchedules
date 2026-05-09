package com.example.medschedules.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.data.repository.MedsRepository;

import java.util.Calendar;
import java.util.List;

public class MedsViewModel extends AndroidViewModel {
    private final MedsRepository repository;

    // Сюди ми будемо записувати дату, яку вибрав користувач у календарі
    private final MutableLiveData<Long> selectedDate = new MutableLiveData<>();

    // Ця LiveData буде автоматично оновлюватися, коли змінюється selectedDate
    private final LiveData<List<MedWithHistory>> dayHistory;

    public MedsViewModel(@NonNull Application application) {
        super(application);
        repository = new MedsRepository(application);

        // Встановлюємо початкову дату — сьогодні
        selectedDate.setValue(System.currentTimeMillis());

        // Магія: коли змінюється дата, автоматично робиться новий запит до бази
        dayHistory = Transformations.switchMap(selectedDate, date -> {
            long start = getStartOfDay(date);
            long end = getEndOfDay(date);
            return repository.getTodayHistoryLiveData(start, end);
        });
    }

    public LiveData<List<MedWithHistory>> getDayHistory() {
        return dayHistory;
    }

    public void setDate(long timestamp) {
        selectedDate.setValue(timestamp);
    }

    // Метод для встановлення часу на 00:00:00:000
    private long getStartOfDay(long timestamp) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    // Метод для встановлення часу на 23:59:59:999
    private long getEndOfDay(long timestamp) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTimeInMillis();
    }
}