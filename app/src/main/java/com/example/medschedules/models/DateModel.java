package com.example.medschedules.models;

public class DateModel {
    public java.util.Calendar calendar;
    public boolean isSelected;

    public DateModel(java.util.Calendar calendar, boolean isSelected) {
        this.calendar = calendar;
        this.isSelected = isSelected;
    }
}
