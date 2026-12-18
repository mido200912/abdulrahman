package com.example.attendancesystem.model;

/**
 * Snapshot of a student's attendance status within a single session.
 */
public class AttendanceRecord {
    private final String studentId;
    private final String studentName;
    private final int year;
    private final boolean present;

    public AttendanceRecord(String studentId, String studentName, boolean present) {
        this(studentId, studentName, 1, present);
    }

    public AttendanceRecord(String studentId, String studentName, int year, boolean present) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.year = (year >= 1 && year <= 3) ? year : 1;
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
