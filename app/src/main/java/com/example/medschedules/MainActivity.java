package com.example.medschedules;

import android.app.DatePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.medschedules.data.local.MedWithHistory;
import com.example.medschedules.models.DateModel;
import com.example.medschedules.services.MedsService;
import com.example.medschedules.services.MedsServiceImpl;
import com.example.medschedules.ui.main.CalendarAdapter;
import com.example.medschedules.utils.NotificationHelper;
import com.example.medschedules.utils.Result;
import com.example.medschedules.viewmodels.MedsViewModel;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.example.medschedules.ui.main.MedsAdapter;
import com.example.medschedules.data.repository.MedsRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import androidx.lifecycle.ViewModelProvider;


public class MainActivity extends AppCompatActivity {


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        NotificationHelper.checkAllPermissions(this);

        // Звертаємося до кореневого контейнера всієї активіті
        View mainRoot = findViewById(R.id.main_activity_root);

        ViewCompat.setOnApplyWindowInsetsListener(mainRoot, (v, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());

            // 1. Захищаємо екран від налізання кнопок Samsung збоку (зліва/справа).
            // Зверху ставимо 0, щоб помаранчева шапка фрагмента красиво заходила під годинник без білих смуг!
            v.setPadding(systemBars.left, 0, systemBars.right, 0);

            // 2. Для нижньої навігації залишаємо твій оригінальний відступ знизу
            bottomNav.setPadding(bottomNav.getPaddingLeft(), bottomNav.getPaddingTop(), bottomNav.getPaddingRight(), systemBars.bottom);

            return windowInsets;
        });

        // Ставимо початковий фрагмент
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new MainFragment())
                    .commit();
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            if (item.getItemId() == R.id.nav_main) selected = new MainFragment();
            else if (item.getItemId() == R.id.nav_courses) selected = new CoursesFragment();
            else if (item.getItemId() == R.id.nav_settings) selected = new SettingsFragment();

            if (selected != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selected)
                        .commit();
            }
            return true;
        });

        // Канал сповіщень залишаємо тут (один раз при запуску)
        createNotificationChannel();
        setupHistoryGenerator();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String channelId = "med_channel";
            CharSequence name = "Нагадування про ліки";
            String description = "Сповіщення про час прийому препаратів";

            // IMPORTANCE_HIGH гарантує звук та появу банера (Heads-up)
            int importance = NotificationManager.IMPORTANCE_HIGH;

            Uri soundUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.sound_notification);

            NotificationChannel channel = new NotificationChannel(channelId, name, importance);
            channel.setDescription(description);

            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build();

            channel.setSound(soundUri, audioAttributes);

            // Додаткові налаштування:
            channel.enableLights(true);
            channel.setLightColor(Color.RED);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{100, 200, 300, 400, 500, 400, 300, 200, 400});

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }





    private void setupHistoryGenerator() {
        androidx.work.Constraints constraints = new androidx.work.Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build();

        androidx.work.PeriodicWorkRequest historyRequest =
                new androidx.work.PeriodicWorkRequest.Builder(
                        com.example.medschedules.workers.MedHistoryWorker.class,
                        24, TimeUnit.HOURS)
                        .setConstraints(constraints)
                        .build();

        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "MedHistoryUpdate",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                historyRequest
        );
    }
}