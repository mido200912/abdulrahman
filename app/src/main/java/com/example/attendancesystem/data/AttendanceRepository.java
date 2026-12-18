package com.example.attendancesystem.data;

import com.example.attendancesystem.model.AttendanceRecord;
import com.example.attendancesystem.model.AttendanceSession;
import com.example.attendancesystem.model.Student;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * In-memory singleton repository storing enrolled students (Years 1-3) and attendance sessions.
 */
public class AttendanceRepository {
    private static AttendanceRepository instance;

    private final ArrayList<Student> students = new ArrayList<>();
    private final ArrayList<AttendanceSession> sessions = new ArrayList<>();
    private long nextSessionId = 1;

    private AttendanceRepository() {
        seedInitialData();
    }

    public static synchronized AttendanceRepository getInstance() {
        if (instance == null) {
            instance = new AttendanceRepository();
        }
        return instance;
    }

    private void seedInitialData() {
        String[] names = {
                "Ahmed Hassan",
                "Sara Mohamed",
                "Omar Khaled",
                "Mariam Ali",
                "Youssef Ibrahim",
                "Nour Mahmoud",
                "Layla Mostafa",
                "Karim Adel",
                "Hana Samir",
                "Mohamed Tarek",
                "Salma Fathy",
                "Abdulrahman Saeed"
        };

        for (int i = 0; i < names.length; i++) {
            String id = String.format(Locale.US, "CS2023-%03d", i + 1);
            int year = (i / 4) + 1; // 1-4 -> Year 1, 5-8 -> Year 2, 9-12 -> Year 3
            students.add(new Student(id, names[i], year));
        }

        saveSession(
                "Mobile Application Development",
                "Section 1",
                dateDaysAgo(4),
                "09:30 AM",
                "Lab 3 - RecyclerView & Adapters",
                buildSeedRecords(3, 8)
        );

        saveSession(
                "Database Systems",
                "Section 2",
                dateDaysAgo(2),
                "11:15 AM",
                "Midterm Review",
                buildSeedRecords(1, 6, 10)
        );
    }

    private List<AttendanceRecord> buildSeedRecords(int... absentIndices) {
        Set<Integer> absentSet = new HashSet<>();
        for (int index : absentIndices) {
            absentSet.add(index);
        }
        List<AttendanceRecord> records = new ArrayList<>(students.size());
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            records.add(new AttendanceRecord(s.getId(), s.getName(), s.getYear(), !absentSet.contains(i)));
        }
        return records;
    }

    private static String dateDaysAgo(int daysAgo) {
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

    public synchronized boolean addStudent(String id, String name) {
        return addStudent(id, name, 1);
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

    public synchronized boolean updateStudent(String originalId, String newId, String newName) {
        return updateStudent(originalId, newId, newName, 1);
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
            List<AttendanceRecord> records
    ) {
        return saveSession(courseName, section, date, "", "", records);
    }

    public synchronized AttendanceSession saveSession(
            String courseName,
            String section,
            String date,
            String notes,
            List<AttendanceRecord> records
    ) {
        return saveSession(courseName, section, date, "", notes, records);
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
            String notes,
            List<AttendanceRecord> records
    ) {
        return updateSession(id, courseName, section, date, "", notes, records);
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

    /**
     * Returns recorded sessions ordered newest first.
     */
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

    /**
     * Returns attendance percentage (0..100) for the given student across all recorded sessions,
     * or -1.0 if the student has not appeared in any session yet.
     */
    public synchronized double getStudentAttendanceRate(String studentId) {
        if (studentId == null) {
            return -1.0;
        }
        int total = 0;
        int present = 0;
        for (AttendanceSession session : sessions) {
            for (AttendanceRecord record : session.getRecords()) {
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
}
