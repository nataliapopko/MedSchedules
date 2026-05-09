package com.example.medschedules.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.medschedules.data.dao.IntakeDao;
import com.example.medschedules.data.dao.MedDao;
import com.example.medschedules.data.entities.IntakeHistory;
import com.example.medschedules.data.entities.MedSchedules;
import com.example.medschedules.data.entities.Meds;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Meds.class, MedSchedules.class, IntakeHistory.class}, version = 2)
public abstract class AppDatabase extends RoomDatabase {
    public abstract MedDao medDao();
    public abstract IntakeDao intakeDao();

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static AppDatabase getInstance(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "medschedules_db")
                            .fallbackToDestructiveMigration() // Для розробки: видаляє стару базу при зміні версії
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
