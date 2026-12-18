package com.example.attendancesystem.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.RequiresApi;

import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.model.AttendanceRecord;
import com.example.attendancesystem.model.AttendanceSession;
import com.example.attendancesystem.model.Student;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Exports attendance sessions or student rosters to Excel-compatible UTF-8 CSV files.
 */
public final class CsvExporter {

    public static class ExportResult {
        private final String fileName;
        private final String location;

        public ExportResult(String fileName, String location) {
            this.fileName = fileName;
            this.location = location;
        }

        public String getFileName() {
            return fileName;
        }

        public String getLocation() {
            return location;
        }
    }

    private CsvExporter() {
    }

    public static ExportResult export(Context ctx, AttendanceSession session) throws IOException {
        String timestamp = new SimpleDateFormat("HHmmss", Locale.US).format(new Date());
        String fileName = "Attendance_"
                + sanitizeFilePart(session.getCourseName()) + "_"
                + sanitizeFilePart(session.getSection()) + "_"
                + sanitizeFilePart(session.getDate()) + "_"
                + timestamp + ".csv";

        String csvContent = buildSessionCsvContent(session);
        return writeCsv(ctx, fileName, csvContent);
    }

    public static ExportResult exportStudents(
            Context ctx,
            List<Student> students,
            AttendanceRepository repo
    ) throws IOException {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String fileName = "Students_Roster_" + timestamp + ".csv";

        StringBuilder sb = new StringBuilder();
        sb.append("Student ID,Student Name,Year,Attendance Rate\r\n");
        for (Student student : students) {
            double rate = repo.getStudentAttendanceRate(student.getId());
            String rateStr = rate < 0 ? "N/A" : String.format(Locale.US, "%.1f%%", rate);
            sb.append(escape(student.getId())).append(',')
                    .append(escape(student.getName())).append(',')
                    .append(escape(student.getYearLabel())).append(',')
                    .append(escape(rateStr)).append("\r\n");
        }
        return writeCsv(ctx, fileName, sb.toString());
    }

    private static ExportResult writeCsv(Context ctx, String fileName, String csvContent)
            throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return exportViaMediaStore(ctx, fileName, csvContent);
        }
        return exportLegacy(ctx, fileName, csvContent);
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private static ExportResult exportViaMediaStore(Context ctx, String fileName, String csvContent)
            throws IOException {
        ContentResolver resolver = ctx.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        values.put(MediaStore.Downloads.IS_PENDING, 1);

        Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            throw new IOException("Unable to create file in Downloads.");
        }

        try (OutputStream out = resolver.openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("Unable to open output stream for Downloads.");
            }
            writeUtf8WithBom(out, csvContent);
        } catch (IOException e) {
            resolver.delete(uri, null, null);
            throw e;
        }

        ContentValues publishValues = new ContentValues();
        publishValues.put(MediaStore.Downloads.IS_PENDING, 0);
        resolver.update(uri, publishValues, null, null);

        return new ExportResult(fileName, "Downloads/" + fileName);
    }

    private static ExportResult exportLegacy(Context ctx, String fileName, String csvContent)
            throws IOException {
        File dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (dir == null) {
            throw new IOException("External documents directory is unavailable.");
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Failed to create directory: " + dir.getAbsolutePath());
        }
        File file = new File(dir, fileName);
        try (FileOutputStream out = new FileOutputStream(file)) {
            writeUtf8WithBom(out, csvContent);
        }
        return new ExportResult(fileName, file.getAbsolutePath());
    }

    private static void writeUtf8WithBom(OutputStream out, String content) throws IOException {
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write(content);
            writer.flush();
        }
    }

    private static String buildSessionCsvContent(AttendanceSession session) {
        StringBuilder sb = new StringBuilder();
        sb.append("Student ID,Student Name,Year,Status,Course,Section,Date,Time\r\n");

        String course = escape(session.getCourseName());
        String section = escape(session.getSection());
        String date = escape(session.getDate());
        String time = escape(session.getTime());

        for (AttendanceRecord record : session.getRecords()) {
            String status = record.isPresent() ? "Present" : "Absent";
            sb.append(escape(record.getStudentId())).append(',')
                    .append(escape(record.getStudentName())).append(',')
                    .append(escape("Year " + record.getYear())).append(',')
                    .append(escape(status)).append(',')
                    .append(course).append(',')
                    .append(section).append(',')
                    .append(date).append(',')
                    .append(time).append("\r\n");
        }
        return sb.toString();
    }

    /**
     * Guards against CSV formula injection and escapes quotes, commas, and newlines.
     */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        String safe = value;
        if (!safe.isEmpty()) {
            char first = safe.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@'
                    || first == '\t' || first == '\r') {
                safe = "'" + safe;
            }
        }
        if (safe.indexOf(',') >= 0 || safe.indexOf('"') >= 0
                || safe.indexOf('\n') >= 0 || safe.indexOf('\r') >= 0) {
            safe = "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private static String sanitizeFilePart(String part) {
        if (part == null || part.trim().isEmpty()) {
            return "Unknown";
        }
        String cleaned = part.trim().replaceAll("[^A-Za-z0-9_-]+", "_");
        cleaned = cleaned.replaceAll("^_+|_+$", "");
        return cleaned.isEmpty() ? "Unknown" : cleaned;
    }
}
