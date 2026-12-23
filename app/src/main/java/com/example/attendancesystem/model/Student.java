package com.example.attendancesystem.model;

public class Student {
    private final String id;
    private final String name;
    private final int year;

    public Student(String id, String name, int year) {
        this.id = id;
        this.name = name;
        if (year >= 1 && year <= 3) {
            this.year = year;
        } else {
            this.year = 1;
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getYear() {
        return year;
    }

    public String getYearLabel() {
        return "Year " + year;
    }
}
