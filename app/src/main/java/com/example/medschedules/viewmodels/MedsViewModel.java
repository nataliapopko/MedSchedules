package com.example.medschedules.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.data.repository.MedsRepository;
import com.example.medschedules.services.MedsService;
import com.example.medschedules.services.MedsServiceImpl;

import java.util.Calendar;
import java.util.List;

public class MedsViewModel extends AndroidViewModel {
    private final MedsRepository repository;
    private final MedsService medsService;


    // Сюди ми будемо записувати дату, яку вибрав користувач у календарі
    private final MutableLiveData<Long> selectedDate = new MutableLiveData<>();

    // Ця LiveData буде автоматично оновлюватися, коли змінюється selectedDate
    private final LiveData<List<MedWithHistory>> dayHistory;

    public MedsViewModel(@NonNull Application application) {
        super(application);
        this.repository = new MedsRepository(application);
        // ВИПРАВЛЕНО: Ініціалізуємо сервіс через його реалізацію
        this.medsService = new MedsServiceImpl(repository);

        selectedDate.setValue(System.currentTimeMillis());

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

    private long getEndOfDay(long timestamp) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);
        calendar.set(Calendar.HOUR_OF_DAY, 23);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 59);
        calendar.set(Calendar.MILLISECOND, 999);
        return calendar.getTimeInMillis();
    }

    public void resetApplication() {
        // Використовуємо сервіс для повного очищення бази даних
        medsService.nukeAllData(result -> {
            if (result instanceof com.example.medschedules.utils.Result.Success) {
                // Після видалення оновлюємо поточну дату, щоб LiveData тригернула порожній список
                Long current = selectedDate.getValue();
                if (current != null) {
                    selectedDate.postValue(current);
                }
            }
        });
    }
}