package com.example.medschedules.models;

public class CourseUIModel {
    public String name;
    public String frequency;
    public String additionalInfo;

    public int id;

    public CourseUIModel(int id, String name, String frequency, String additionalInfo) {
        this.id = id;
        this.name = name;
        this.frequency = frequency;
        this.additionalInfo = additionalInfo;
    }
}