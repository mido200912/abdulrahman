package com.example.attendancesystem.model;

import java.util.ArrayList;
import java.util.List;

public class AttendanceSession {
    private final long id;
    private final String courseName;
    private final String section;
    private final String date;
    private final String time;
    private final String notes;
    private final List<AttendanceRecord> records;

    public AttendanceSession(
            long id,
            String courseName,
            String section,
            String date,
            String time,
            String notes,
            List<AttendanceRecord> records
    ) {
        this.id = id;
        this.courseName = courseName;
        this.section = section;
        this.date = date;
        this.time = time != null ? time.trim() : "";
        this.notes = notes != null ? notes.trim() : "";
        // نحتفظ بنسخة من القائمة حتى لا تتغير بيانات الجلسة من الخارج
        this.records = new ArrayList<>(records);
    }

    public long getId() {
        return id;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getSection() {
        return section;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public String getNotes() {
        return notes;
    }

    public List<AttendanceRecord> getRecords() {
        return new ArrayList<>(records);
    }

    public int getPresentCount() {
        int count = 0;
        for (AttendanceRecord record : records) {
            if (record.isPresent()) {
                count++;
            }
        }
        return count;
    }

    public int getAbsentCount() {
        return getTotalCount() - getPresentCount();
    }

    public int getTotalCount() {
        return records.size();
    }

    public double getAttendancePercentage() {
        int total = getTotalCount();
        if (total == 0) {
            return 0.0;
        }
        return (getPresentCount() * 100.0) / total;
    }
}
