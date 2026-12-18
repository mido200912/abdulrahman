package com.example.attendancesystem;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.attendancesystem.adapter.StudentAttendanceAdapter;
import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.model.AttendanceRecord;
import com.example.attendancesystem.model.AttendanceSession;
import com.example.attendancesystem.util.CsvExporter;
import com.example.attendancesystem.util.DarkDialogHelper;
import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.util.Locale;

/**
 * Displays complete summary, filterable student breakdown, edit/delete actions, and CSV export.
 */
public class SessionDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_SESSION_ID = "sessionId";

    private AttendanceRepository repository;
    private long sessionId = -1L;
    private AttendanceSession session;
    private StudentAttendanceAdapter.FilterMode filterMode = StudentAttendanceAdapter.FilterMode.ALL;

    private TextView tvCourseName;
    private TextView tvSectionDate;
    private TextView tvNotes;
    private TextView tvPresentCount;
    private TextView tvAbsentCount;
    private TextView tvPercentage;
    private TextView chipAll;
    private TextView chipPresent;
    private TextView chipAbsent;
    private LinearLayout studentListContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session_details);

        repository = AttendanceRepository.getInstance();
        sessionId = getIntent().getLongExtra(EXTRA_SESSION_ID, -1L);

        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnEditSession = findViewById(R.id.btnEditSession);
        ImageButton btnDeleteSession = findViewById(R.id.btnDeleteSession);
        tvCourseName = findViewById(R.id.tvCourseName);
        tvSectionDate = findViewById(R.id.tvSectionDate);
        tvNotes = findViewById(R.id.tvNotes);
        tvPresentCount = findViewById(R.id.tvPresentCount);
        tvAbsentCount = findViewById(R.id.tvAbsentCount);
        tvPercentage = findViewById(R.id.tvPercentage);
        chipAll = findViewById(R.id.chipAll);
        chipPresent = findViewById(R.id.chipPresent);
        chipAbsent = findViewById(R.id.chipAbsent);
        studentListContainer = findViewById(R.id.studentListContainer);
        MaterialButton btnExportCsv = findViewById(R.id.btnExportCsv);

        btnBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        btnEditSession.setOnClickListener(v -> {
            if (session == null) {
                return;
            }
            Intent intent = new Intent(this, TakeAttendanceActivity.class);
            intent.putExtra(TakeAttendanceActivity.EXTRA_EDIT_SESSION_ID, session.getId());
            startActivity(intent);
        });

        btnDeleteSession.setOnClickListener(v -> confirmDeleteSession());
        btnExportCsv.setOnClickListener(v -> exportSessionCsv());

        chipAll.setOnClickListener(v -> setFilterMode(StudentAttendanceAdapter.FilterMode.ALL));
        chipPresent.setOnClickListener(v -> setFilterMode(StudentAttendanceAdapter.FilterMode.PRESENT));
        chipAbsent.setOnClickListener(v -> setFilterMode(StudentAttendanceAdapter.FilterMode.ABSENT));

        loadAndBindSession();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAndBindSession();
    }

    private void loadAndBindSession() {
        session = repository.getSessionById(sessionId);
        if (session == null) {
            Toast.makeText(this, R.string.toast_session_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvCourseName.setText(session.getCourseName());
        String time = session.getTime();
        if (time != null && !time.isEmpty()) {
            tvSectionDate.setText(getString(
                    R.string.section_date_time_format,
                    session.getSection(),
                    session.getDate(),
                    time
            ));
        } else {
            tvSectionDate.setText(getString(
                    R.string.section_date_format,
                    session.getSection(),
                    session.getDate()
            ));
        }

        String notes = session.getNotes();
        if (notes != null && !notes.isEmpty()) {
            tvNotes.setText(notes);
            tvNotes.setVisibility(View.VISIBLE);
        } else {
            tvNotes.setVisibility(View.GONE);
        }

        tvPresentCount.setText(String.valueOf(session.getPresentCount()));
        tvAbsentCount.setText(String.valueOf(session.getAbsentCount()));

        double pct = session.getAttendancePercentage();
        tvPercentage.setText(String.format(Locale.US, "%.1f%%", pct));
        tvPercentage.setTextColor(ContextCompat.getColor(
                this,
                pct >= 75.0 ? R.color.present_text : R.color.absent_text
        ));

        populateStudentRows();
    }

    private void setFilterMode(StudentAttendanceAdapter.FilterMode mode) {
        this.filterMode = mode;
        styleChip(chipAll, mode == StudentAttendanceAdapter.FilterMode.ALL);
        styleChip(chipPresent, mode == StudentAttendanceAdapter.FilterMode.PRESENT);
        styleChip(chipAbsent, mode == StudentAttendanceAdapter.FilterMode.ABSENT);
        populateStudentRows();
    }

    private void styleChip(TextView chip, boolean active) {
        if (active) {
            chip.setBackgroundResource(R.drawable.bg_chip_active);
            chip.setTextColor(ContextCompat.getColor(this, R.color.btn_primary_text));
        } else {
            chip.setBackgroundResource(R.drawable.bg_chip_inactive);
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void populateStudentRows() {
        if (session == null) {
            return;
        }
        studentListContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AttendanceRecord record : session.getRecords()) {
            if (filterMode == StudentAttendanceAdapter.FilterMode.PRESENT && !record.isPresent()) {
                continue;
            }
            if (filterMode == StudentAttendanceAdapter.FilterMode.ABSENT && record.isPresent()) {
                continue;
            }

            View row = inflater.inflate(R.layout.item_session_student, studentListContainer, false);
            TextView tvStudentName = row.findViewById(R.id.tvStudentName);
            TextView tvStudentId = row.findViewById(R.id.tvStudentId);
            TextView tvStatusBadge = row.findViewById(R.id.tvStatusBadge);

            tvStudentName.setText(record.getStudentName());
            tvStudentId.setText(getString(
                    R.string.student_id_year_format,
                    record.getStudentId(),
                    record.getYear()
            ));

            if (record.isPresent()) {
                tvStatusBadge.setText(R.string.status_present);
                tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_present);
                tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.present_text));
            } else {
                tvStatusBadge.setText(R.string.status_absent);
                tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_absent);
                tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.absent_text));
            }
            studentListContainer.addView(row);
        }
    }

    private void confirmDeleteSession() {
        if (session == null) {
            return;
        }
        DarkDialogHelper.showConfirm(
                this,
                getString(R.string.dialog_delete_session_title),
                getString(
                        R.string.dialog_delete_session_message,
                        session.getCourseName(),
                        session.getSection(),
                        session.getDate()
                ),
                getString(R.string.action_delete),
                getString(R.string.action_cancel),
                true,
                () -> {
                    if (repository.deleteSession(session.getId())) {
                        Toast.makeText(this, R.string.toast_session_deleted, Toast.LENGTH_SHORT).show();
                        finish();
                    }
                }
        );
    }

    private void exportSessionCsv() {
        if (session == null) {
            return;
        }
        try {
            CsvExporter.ExportResult result = CsvExporter.export(this, session);
            Toast.makeText(
                    this,
                    getString(R.string.toast_export_saved, result.getFileName()),
                    Toast.LENGTH_SHORT
            ).show();

            DarkDialogHelper.showConfirm(
                    this,
                    getString(R.string.dialog_export_complete_title),
                    getString(
                            R.string.dialog_export_complete_message,
                            result.getFileName(),
                            result.getLocation()
                    ),
                    getString(R.string.action_ok),
                    null,
                    false,
                    null
            );
        } catch (IOException e) {
            String errorText = e.getMessage() != null ? e.getMessage() : getString(R.string.error_export_failed);
            Toast.makeText(this, errorText, Toast.LENGTH_LONG).show();
            DarkDialogHelper.showConfirm(
                    this,
                    getString(R.string.dialog_export_failed_title),
                    errorText,
                    getString(R.string.action_ok),
                    null,
                    true,
                    null
            );
        }
    }
}
