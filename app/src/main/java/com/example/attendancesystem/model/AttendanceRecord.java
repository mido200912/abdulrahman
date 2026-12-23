package com.example.attendancesystem.model;

public class AttendanceRecord {
    private final String studentId;
    private final String studentName;
    private final int year;
    private final boolean present;

    public AttendanceRecord(String studentId, String studentName, int year, boolean present) {
        this.studentId = studentId;
        this.studentName = studentName;
        if (year >= 1 && year <= 3) {
            this.year = year;
        } else {
            this.year = 1;
        }
        this.present = present;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public int getYear() {
        return year;
    }

    public boolean isPresent() {
        return present;
    }
}
