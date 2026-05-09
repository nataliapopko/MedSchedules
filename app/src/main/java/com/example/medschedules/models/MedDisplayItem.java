package com.example.medschedules.models;

import com.example.medschedules.data.local.MedWithHistory;

public class MedDisplayItem {
    private static final int TYPE_MED = 0;
    private static final int TYPE_HEADER_ARCHIVE = 1;
    private static final int TYPE_TIME_DIVIDER = 2; // Якщо захочеш розділювачі часу

    private boolean isArchiveExpanded = false;

    public int type;
    public String time;       // Для заголовка часу
    public MedWithHistory med; // Для картки ліків
    public boolean isExpanded = false; // Для секції архіву

    // Конструктор для часу
    public MedDisplayItem(int type, String time) {
        this.type = type;
        this.time = time;
    }

    // Конструктор для ліків
    public MedDisplayItem(int type, MedWithHistory med) {
        this.type = type;
        this.med = med;
    }
}