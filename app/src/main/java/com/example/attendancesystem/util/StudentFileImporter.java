package com.example.attendancesystem.util;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Xml;

import com.example.attendancesystem.data.AttendanceRepository;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class StudentFileImporter {

    private static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    private static final Pattern STUDENT_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9][A-Za-z0-9-]{2,19}$");

    public static class ImportResult {
        private final String fileName;
        private final int added;
        private final int skippedDuplicates;
        private final int invalidRows;

        public ImportResult(String fileName, int added, int skippedDuplicates, int invalidRows) {
            this.fileName = fileName;
            this.added = added;
            this.skippedDuplicates = skippedDuplicates;
            this.invalidRows = invalidRows;
        }

        public String getFileName() {
            return fileName;
        }

        public int getAdded() {
            return added;
        }

        public int getSkippedDuplicates() {
            return skippedDuplicates;
        }

        public int getInvalidRows() {
            return invalidRows;
        }
    }

    private StudentFileImporter() {
    }

    public static ImportResult importFromUri(
            Context ctx,
            Uri uri,
            AttendanceRepository repo
    ) throws IOException {
        String fileName = resolveFileName(ctx, uri);
        byte[] bytes = readAllBytes(ctx.getContentResolver(), uri);
        if (bytes.length == 0) {
            throw new IOException("The selected file is empty.");
        }

        // ملفات xlsx تبدأ بتوقيع ملفات ZIP (PK)
        boolean isZip = bytes.length >= 2 && bytes[0] == 0x50 && bytes[1] == 0x4B;
        boolean isXlsxName = fileName.toLowerCase(Locale.US).endsWith(".xlsx");

        List<String[]> rows;
        if (isZip || isXlsxName) {
            if (!isZip) {
                throw new IOException("Invalid .xlsx file format.");
            }
            rows = parseXlsx(bytes);
        } else {
            rows = parseCsv(bytes);
        }

        if (rows.isEmpty()) {
            throw new IOException("No rows found in the selected file.");
        }

        return processRows(fileName, rows, repo);
    }

    private static ImportResult processRows(
            String fileName,
            List<String[]> rows,
            AttendanceRepository repo
    ) {
        int idCol = 0;
        int nameCol = 1;
        int yearCol = 2;
        int startRow = 0;

        while (startRow < rows.size() && isRowBlank(rows.get(startRow))) {
            startRow++;
        }

        if (startRow < rows.size()) {
            String[] first = rows.get(startRow);
            if (looksLikeHeader(first)) {
                int detectedId = -1;
                int detectedName = -1;
                int detectedYear = -1;
                for (int c = 0; c < first.length; c++) {
                    String h = cleanCell(first[c]).toLowerCase(Locale.US);
                    if (h.contains("id") || h.contains("code") || h.contains("كود")) {
                        if (detectedId < 0) {
                            detectedId = c;
                        }
                    } else if (h.contains("name") || h.contains("student") || h.contains("اسم")) {
                        if (detectedName < 0) {
                            detectedName = c;
                        }
                    } else if (h.contains("year") || h.contains("grade") || h.contains("level") || h.contains("سنة")) {
                        if (detectedYear < 0) {
                            detectedYear = c;
                        }
                    }
                }
                if (detectedId >= 0) {
                    idCol = detectedId;
                }
                if (detectedName >= 0) {
                    nameCol = detectedName;
                }
                if (detectedYear >= 0) {
                    yearCol = detectedYear;
                }
                startRow++;
            }
        }

        int added = 0;
        int skippedDuplicates = 0;
        int invalidRows = 0;

        for (int r = startRow; r < rows.size(); r++) {
            String[] row = rows.get(r);
            if (isRowBlank(row)) {
                continue;
            }

            String rawId = idCol < row.length ? cleanCell(row[idCol]) : "";
            String rawName = nameCol < row.length ? cleanCell(row[nameCol]) : "";
            String rawYear = yearCol < row.length ? cleanCell(row[yearCol]) : "";

            // إزالة .0 في حالة حفظ الكود كرقم داخل الإكسيل
            if (rawId.endsWith(".0") && rawId.length() > 2) {
                rawId = rawId.substring(0, rawId.length() - 2);
            }

            // تبديل العمودين تلقائياً لو كان الملف يبدأ بالاسم ثم الكود
            if (!STUDENT_ID_PATTERN.matcher(rawId).matches()
                    && STUDENT_ID_PATTERN.matcher(rawName).matches()
                    && rawId.length() >= 2) {
                String tmp = rawId;
                rawId = rawName;
                rawName = tmp;
            }

            if (rawName.length() < 2 || rawName.length() > 50
                    || !STUDENT_ID_PATTERN.matcher(rawId).matches()) {
                invalidRows++;
                continue;
            }

            int year = parseYear(rawYear);
            if (repo.isStudentIdTaken(rawId)) {
                skippedDuplicates++;
            } else if (repo.addStudent(rawId, rawName, year)) {
                added++;
            } else {
                invalidRows++;
            }
        }

        return new ImportResult(fileName, added, skippedDuplicates, invalidRows);
    }

    private static boolean looksLikeHeader(String[] row) {
        for (String cell : row) {
            String h = cleanCell(cell).toLowerCase(Locale.US);
            if (h.contains("student id") || h.contains("student name")
                    || h.equals("id") || h.equals("name")
                    || h.contains("year") || h.contains("code")) {
                return true;
            }
        }
        return false;
    }

    private static int parseYear(String rawYear) {
        if (rawYear == null || rawYear.isEmpty()) {
            return 1;
        }
        String normalized = rawYear.trim().toLowerCase(Locale.US);
        if (normalized.equals("2") || normalized.equals("2.0")
                || normalized.contains("year 2") || normalized.contains("second")) {
            return 2;
        }
        if (normalized.equals("3") || normalized.equals("3.0")
                || normalized.contains("year 3") || normalized.contains("third")) {
            return 3;
        }
        return 1;
    }

    private static String cleanCell(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("'")) {
            trimmed = trimmed.substring(1).trim();
        }
        return trimmed;
    }

    private static boolean isRowBlank(String[] row) {
        if (row == null || row.length == 0) {
            return true;
        }
        for (String cell : row) {
            if (cell != null && !cell.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static List<String[]> parseXlsx(byte[] zipBytes) throws IOException {
        byte[] sharedStringsBytes = null;
        byte[] sheetBytes = null;

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName().toLowerCase(Locale.US);
                if ("xl/sharedstrings.xml".equals(name)) {
                    sharedStringsBytes = readZipEntry(zis);
                } else if ("xl/worksheets/sheet1.xml".equals(name)
                        || (sheetBytes == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml"))) {
                    sheetBytes = readZipEntry(zis);
                }
            }
        }

        if (sheetBytes == null) {
            throw new IOException("No worksheet found inside the .xlsx file.");
        }

        try {
            List<String> sharedStrings;
            if (sharedStringsBytes != null) {
                sharedStrings = parseSharedStrings(sharedStringsBytes);
            } else {
                sharedStrings = new ArrayList<>();
            }
            return parseWorksheet(sheetBytes, sharedStrings);
        } catch (XmlPullParserException e) {
            throw new IOException("Unable to parse Excel XML content.", e);
        }
    }

    private static List<String> parseSharedStrings(byte[] xmlBytes)
            throws XmlPullParserException, IOException {
        List<String> strings = new ArrayList<>();
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new ByteArrayInputStream(xmlBytes), "UTF-8");

        StringBuilder currentSi = null;
        boolean inText = false;
        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            String tag = parser.getName();
            if (event == XmlPullParser.START_TAG) {
                if ("si".equals(tag)) {
                    currentSi = new StringBuilder();
                } else if ("t".equals(tag) && currentSi != null) {
                    inText = true;
                }
            } else if (event == XmlPullParser.TEXT) {
                if (inText && currentSi != null) {
                    currentSi.append(parser.getText());
                }
            } else if (event == XmlPullParser.END_TAG) {
                if ("t".equals(tag)) {
                    inText = false;
                } else if ("si".equals(tag) && currentSi != null) {
                    strings.add(currentSi.toString());
                    currentSi = null;
                }
            }
            event = parser.next();
        }
        return strings;
    }

    private static List<String[]> parseWorksheet(byte[] xmlBytes, List<String> sharedStrings)
            throws XmlPullParserException, IOException {
        List<String[]> rows = new ArrayList<>();
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new ByteArrayInputStream(xmlBytes), "UTF-8");

        Map<Integer, String> currentRow = null;
        int maxCol = -1;
        int seqCol = 0;

        boolean inCell = false;
        int cellCol = 0;
        String cellType = null;
        StringBuilder cellVal = null;
        boolean captureText = false;

        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            String tag = parser.getName();
            if (event == XmlPullParser.START_TAG) {
                if ("row".equals(tag)) {
                    currentRow = new HashMap<>();
                    maxCol = -1;
                    seqCol = 0;
                } else if ("c".equals(tag) && currentRow != null) {
                    inCell = true;
                    String ref = parser.getAttributeValue(null, "r");
                    cellCol = parseColumnIndex(ref, seqCol);
                    cellType = parser.getAttributeValue(null, "t");
                    cellVal = new StringBuilder();
                    captureText = false;
                } else if (inCell && ("v".equals(tag) || "t".equals(tag))) {
                    captureText = true;
                }
            } else if (event == XmlPullParser.TEXT) {
                if (captureText && cellVal != null) {
                    cellVal.append(parser.getText());
                }
            } else if (event == XmlPullParser.END_TAG) {
                if (inCell && ("v".equals(tag) || "t".equals(tag))) {
                    captureText = false;
                } else if ("c".equals(tag) && inCell && currentRow != null) {
                    String raw = cellVal != null ? cellVal.toString() : "";
                    String resolved = raw;
                    if ("s".equals(cellType)) {
                        try {
                            int idx = Integer.parseInt(raw.trim());
                            if (idx >= 0 && idx < sharedStrings.size()) {
                                resolved = sharedStrings.get(idx);
                            } else {
                                resolved = "";
                            }
                        } catch (NumberFormatException ignored) {
                            resolved = "";
                        }
                    } else if ("b".equals(cellType)) {
                        resolved = "1".equals(raw.trim()) ? "TRUE" : "FALSE";
                    }
                    currentRow.put(cellCol, resolved);
                    if (cellCol > maxCol) {
                        maxCol = cellCol;
                    }
                    seqCol = cellCol + 1;
                    inCell = false;
                    cellVal = null;
                } else if ("row".equals(tag) && currentRow != null) {
                    if (maxCol >= 0) {
                        String[] arr = new String[maxCol + 1];
                        for (int i = 0; i <= maxCol; i++) {
                            String v = currentRow.get(i);
                            arr[i] = v != null ? v : "";
                        }
                        rows.add(arr);
                    }
                    currentRow = null;
                }
            }
            event = parser.next();
        }
        return rows;
    }

    private static int parseColumnIndex(String cellRef, int fallback) {
        if (cellRef == null || cellRef.isEmpty()) {
            return fallback;
        }
        int col = 0;
        boolean hasLetter = false;
        for (int i = 0; i < cellRef.length(); i++) {
            char ch = cellRef.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                col = col * 26 + (ch - 'A' + 1);
                hasLetter = true;
            } else if (ch >= 'a' && ch <= 'z') {
                col = col * 26 + (ch - 'a' + 1);
                hasLetter = true;
            } else {
                break;
            }
        }
        if (hasLetter) {
            return col - 1;
        }
        return fallback;
    }

    private static List<String[]> parseCsv(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        char delimiter = detectDelimiter(text);
        List<String[]> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;

        int len = text.length();
        for (int i = 0; i < len; i++) {
            char ch = text.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == delimiter) {
                    currentRow.add(field.toString());
                    field.setLength(0);
                } else if (ch == '\r' || ch == '\n') {
                    if (ch == '\r' && i + 1 < len && text.charAt(i + 1) == '\n') {
                        i++;
                    }
                    currentRow.add(field.toString());
                    field.setLength(0);
                    rows.add(currentRow.toArray(new String[0]));
                    currentRow.clear();
                } else {
                    field.append(ch);
                }
            }
        }

        if (field.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(field.toString());
            rows.add(currentRow.toArray(new String[0]));
        }
        return rows;
    }

    private static char detectDelimiter(String text) {
        int lineEnd = text.indexOf('\n');
        String firstLine;
        if (lineEnd >= 0) {
            firstLine = text.substring(0, lineEnd);
        } else {
            firstLine = text;
        }
        if (firstLine.contains(";") && !firstLine.contains(",")) {
            return ';';
        }
        return ',';
    }

    private static byte[] readAllBytes(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("Unable to open the selected file.");
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int total = 0;
            int read;
            while ((read = in.read(chunk)) != -1) {
                total += read;
                if (total > MAX_FILE_BYTES) {
                    throw new IOException("File is too large (max 10 MB).");
                }
                buffer.write(chunk, 0, read);
            }
            return buffer.toByteArray();
        }
    }

    private static byte[] readZipEntry(ZipInputStream zis) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = zis.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static String resolveFileName(Context ctx, Uri uri) {
        try (Cursor cursor = ctx.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    String name = cursor.getString(idx);
                    if (name != null && !name.trim().isEmpty()) {
                        return name.trim();
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        String last = uri.getLastPathSegment();
        if (last != null) {
            return last;
        }
        return "students_import";
    }
}
