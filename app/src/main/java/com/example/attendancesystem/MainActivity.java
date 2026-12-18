package com.example.attendancesystem;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.util.BottomNavHelper;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Dashboard home screen with live KPIs, quick session setup card, and persistent bottom nav.
 */
public class MainActivity extends AppCompatActivity {

    private AttendanceRepository repository;
    private TextView tvStudentCount;
    private TextView tvSessionCount;
    private TextView tvAvgRate;
    private EditText etCourseName;
    private EditText etSection;
    private EditText etDate;
    private EditText etNotes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = AttendanceRepository.getInstance();

        TextView tvTodaySubtitle = findViewById(R.id.tvTodaySubtitle);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        tvSessionCount = findViewById(R.id.tvSessionCount);
        tvAvgRate = findViewById(R.id.tvAvgRate);

        etCourseName = findViewById(R.id.etCourseName);
        etSection = findViewById(R.id.etSection);
        etDate = findViewById(R.id.etDate);
        etNotes = findViewById(R.id.etNotes);
        Button btnStartAttendance = findViewById(R.id.btnStartAttendance);

        Date now = new Date();
        tvTodaySubtitle.setText(new SimpleDateFormat("EEE, MMM dd, yyyy", Locale.US).format(now));
        etDate.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now));

        btnStartAttendance.setOnClickListener(v -> handleStartAttendance());

        BottomNavHelper.setup(this, BottomNavHelper.Tab.HOME);
        refreshStats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStats();
    }

    private void refreshStats() {
        tvStudentCount.setText(String.valueOf(repository.getStudentCount()));
        tvSessionCount.setText(String.valueOf(repository.getSessionCount()));
        double avg = repository.getAverageAttendanceRate();
        tvAvgRate.setText(String.format(Locale.US, "%.0f%%", avg));
    }

    private void handleStartAttendance() {
        String course = etCourseName.getText().toString().trim();
        String section = etSection.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        if (course.isEmpty()) {
            etCourseName.setError(getString(R.string.error_required));
            etCourseName.requestFocus();
            Toast.makeText(this, R.string.toast_fill_session_details, Toast.LENGTH_SHORT).show();
            return;
        }
        if (section.isEmpty()) {
            etSection.setError(getString(R.string.error_required));
            etSection.requestFocus();
            Toast.makeText(this, R.string.toast_fill_session_details, Toast.LENGTH_SHORT).show();
            return;
        }
        if (date.isEmpty()) {
            etDate.setError(getString(R.string.error_required));
            etDate.requestFocus();
            Toast.makeText(this, R.string.toast_fill_session_details, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isValidIsoDate(date)) {
            etDate.setError(getString(R.string.error_invalid_date));
            etDate.requestFocus();
            Toast.makeText(this, R.string.error_invalid_date, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, TakeAttendanceActivity.class);
        intent.putExtra(TakeAttendanceActivity.EXTRA_COURSE_NAME, course);
        intent.putExtra(TakeAttendanceActivity.EXTRA_SECTION, section);
        intent.putExtra(TakeAttendanceActivity.EXTRA_DATE, date);
        intent.putExtra(TakeAttendanceActivity.EXTRA_NOTES, notes);
        startActivity(intent);
    }

    private boolean isValidIsoDate(String value) {
        if (value.length() != 10) {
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
