package com.example.attendancesystem.data;

import com.example.attendancesystem.model.AttendanceRecord;
import com.example.attendancesystem.model.AttendanceSession;
import com.example.attendancesystem.model.Student;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AttendanceRepository {
    private static AttendanceRepository instance;

    private final ArrayList<Student> students = new ArrayList<>();
    private final ArrayList<AttendanceSession> sessions = new ArrayList<>();
    private long nextSessionId = 1;

    private AttendanceRepository() {
        addDefaultData();
    }

    public static synchronized AttendanceRepository getInstance() {
        if (instance == null) {
            instance = new AttendanceRepository();
        }
        return instance;
    }

    private void addDefaultData() {
        String[] names = {
                "Ahmed Hassan",
                "Youssef Tarek",
                "Mariam Adel",
                "Omar Khaled",
                "Salma Mostafa",
                "Karim Nabil",
                "Nourhan Samir",
                "Mahmoud Fathy",
                "Hana Ibrahim",
                "Ziad Mohamed",
                "Laila Sherif",
                "Abdulrahman Saeed"
        };

        for (int i = 0; i < names.length; i++) {
            String id = String.format(Locale.US, "CS2024-%03d", i + 1);
            int year = (i / 4) + 1;
            students.add(new Student(id, names[i], year));
        }

        saveSession(
                "Mobile Application Development",
                "Section 1",
                getDateBeforeDays(4),
                "09:30 AM",
                "Lab 3 - RecyclerView and Adapters",
                createSampleRecords(new int[]{3, 8})
        );

        saveSession(
                "Data Structures",
                "Section 2",
                getDateBeforeDays(2),
                "11:15 AM",
                "Linked Lists and Stacks",
                createSampleRecords(new int[]{1, 6, 10})
        );
    }

    private List<AttendanceRecord> createSampleRecords(int[] absentIndexes) {
        List<AttendanceRecord> records = new ArrayList<>();
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            boolean isPresent = true;
            for (int absentIndex : absentIndexes) {
                if (i == absentIndex) {
                    isPresent = false;
                    break;
                }
            }
            records.add(new AttendanceRecord(s.getId(), s.getName(), s.getYear(), isPresent));
        }
        return records;
    }

    private String getDateBeforeDays(int daysAgo) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(calendar.getTime());
    }

    public synchronized List<Student> getStudents() {
        return new ArrayList<>(students);
    }

    public synchronized int getStudentCount() {
        return students.size();
    }

    public synchronized int getSessionCount() {
        return sessions.size();
    }

    public synchronized boolean isStudentIdTaken(String id) {
        return isStudentIdTakenExcluding(id, null);
    }

    public synchronized boolean isStudentIdTakenExcluding(String id, String excludedOriginalId) {
        if (id == null) {
            return false;
        }
        String normalized = id.trim();
        for (Student student : students) {
            if (excludedOriginalId != null && student.getId().equalsIgnoreCase(excludedOriginalId.trim())) {
                continue;
            }
            if (student.getId().equalsIgnoreCase(normalized)) {
                return true;
            }
        }
        return false;
    }

    public synchronized boolean addStudent(String id, String name, int year) {
        if (id == null || name == null) {
            return false;
        }
        String cleanId = id.trim();
        String cleanName = name.trim();
        if (cleanId.isEmpty() || cleanName.isEmpty() || isStudentIdTaken(cleanId)) {
            return false;
        }
        students.add(new Student(cleanId, cleanName, year));
        return true;
    }

    public synchronized boolean updateStudent(String originalId, String newId, String newName, int year) {
        if (originalId == null || newId == null || newName == null) {
            return false;
        }
        String cleanOrig = originalId.trim();
        String cleanNewId = newId.trim();
        String cleanNewName = newName.trim();
        if (cleanNewId.isEmpty() || cleanNewName.isEmpty()) {
            return false;
        }
        if (isStudentIdTakenExcluding(cleanNewId, cleanOrig)) {
            return false;
        }
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getId().equalsIgnoreCase(cleanOrig)) {
                students.set(i, new Student(cleanNewId, cleanNewName, year));
                return true;
            }
        }
        return false;
    }

    public synchronized boolean deleteStudent(String id) {
        if (id == null) {
            return false;
        }
        String cleanId = id.trim();
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getId().equalsIgnoreCase(cleanId)) {
                students.remove(i);
                return true;
            }
        }
        return false;
    }

    public synchronized AttendanceSession saveSession(
            String courseName,
            String section,
            String date,
            String time,
            String notes,
            List<AttendanceRecord> records
    ) {
        AttendanceSession session = new AttendanceSession(
                nextSessionId++,
                courseName,
                section,
                date,
                time,
                notes,
                records
        );
        sessions.add(session);
        return session;
    }

    public synchronized AttendanceSession updateSession(
            long id,
            String courseName,
            String section,
            String date,
            String time,
            String notes,
            List<AttendanceRecord> records
    ) {
        for (int i = 0; i < sessions.size(); i++) {
            if (sessions.get(i).getId() == id) {
                AttendanceSession updated = new AttendanceSession(
                        id,
                        courseName,
                        section,
                        date,
                        time,
                        notes,
                        records
                );
                sessions.set(i, updated);
                return updated;
            }
        }
        return null;
    }

    public synchronized boolean deleteSession(long id) {
        for (int i = 0; i < sessions.size(); i++) {
            if (sessions.get(i).getId() == id) {
                sessions.remove(i);
                return true;
            }
        }
        return false;
    }

    public synchronized List<AttendanceSession> getSessions() {
        List<AttendanceSession> copy = new ArrayList<>(sessions);
        Collections.reverse(copy);
        return copy;
    }

    public synchronized AttendanceSession getSessionById(long id) {
        for (AttendanceSession session : sessions) {
            if (session.getId() == id) {
                return session;
            }
        }
        return null;
    }

    public synchronized double getAverageAttendanceRate() {
        if (sessions.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (AttendanceSession session : sessions) {
            sum += session.getAttendancePercentage();
        }
        return sum / sessions.size();
    }

    // ترجع -1 لو الطالب ملهوش أي جلسة مسجلة
    public synchronized double getStudentAttendanceRate(String studentId) {
        if (studentId == null) {
            return -1.0;
        }
        int total = 0;
        int present = 0;
        for (AttendanceSession session : sessions) {
            List<AttendanceRecord> records = session.getRecords();
            for (AttendanceRecord record : records) {
                if (record.getStudentId().equalsIgnoreCase(studentId)) {
                    total++;
                    if (record.isPresent()) {
                        present++;
                    }
                }
            }
        }
        if (total == 0) {
            return -1.0;
        }
        return (present * 100.0) / total;
    }

    public static boolean isValidDate(String value) {
        if (value == null || value.length() != 10) {
            return false;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setLenient(false);
        try {
            Date parsed = sdf.parse(value);
            return parsed != null && sdf.format(parsed).equals(value);
        } catch (ParseException e) {
            return false;
        }
    }
}
