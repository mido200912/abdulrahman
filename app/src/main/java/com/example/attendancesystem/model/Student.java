package com.example.attendancesystem.model;

/**
 * Immutable model representing an enrolled student with an academic year (1, 2, or 3).
 */
public class Student {
    private final String id;
    private final String name;
    private final int year;

    public Student(String id, String name) {
        this(id, name, 1);
    }

    public Student(String id, String name, int year) {
        this.id = id;
        this.name = name;
        this.year = (year >= 1 && year <= 3) ? year : 1;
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
