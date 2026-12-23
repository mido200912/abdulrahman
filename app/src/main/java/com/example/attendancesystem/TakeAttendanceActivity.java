package com.example.attendancesystem;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.attendancesystem.adapter.StudentAttendanceAdapter;
import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.model.AttendanceRecord;
import com.example.attendancesystem.model.AttendanceSession;
import com.example.attendancesystem.model.Student;
import com.example.attendancesystem.util.DarkDialogHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TakeAttendanceActivity extends AppCompatActivity {

    public static final String EXTRA_COURSE_NAME = "courseName";
    public static final String EXTRA_SECTION = "section";
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_NOTES = "notes";
    public static final String EXTRA_EDIT_SESSION_ID = "editSessionId";
    private static final String STATE_PRESENT_STATES = "states";

    private AttendanceRepository repository;
    private long editSessionId = -1L;
    private boolean isEditMode = false;

    private String courseName;
    private String section;
    private String date;
    private String sessionTime = "";
    private String notes = "";

    private List<Student> students;
    private StudentAttendanceAdapter adapter;
    private StudentAttendanceAdapter.FilterMode filterMode = StudentAttendanceAdapter.FilterMode.ALL;
    private int selectedYearFilter = 0;

    private TextView tvCourseHeader;
    private TextView tvSectionDateHeader;
    private TextView tvPresentCount;
    private TextView tvAbsentCount;
    private TextView tvRateCount;
    private EditText etSearchStudents;
    private TextView chipAll;
    private TextView chipPresent;
    private TextView chipAbsent;
    private TextView chipYearAll;
    private TextView chipYear1;
    private TextView chipYear2;
    private TextView chipYear3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_take_attendance);

        repository = AttendanceRepository.getInstance();
        editSessionId = getIntent().getLongExtra(EXTRA_EDIT_SESSION_ID, -1L);
        isEditMode = editSessionId >= 0;

        boolean[] initialStates = null;

        // في وضع التعديل نستخدم بيانات الجلسة المحفوظة بدلاً من قائمة الطلاب الحالية
        if (isEditMode) {
            AttendanceSession existing = repository.getSessionById(editSessionId);
            if (existing == null) {
                Toast.makeText(this, R.string.toast_session_not_found, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            courseName = existing.getCourseName();
            section = existing.getSection();
            date = existing.getDate();
            sessionTime = existing.getTime();
            notes = existing.getNotes();

            List<AttendanceRecord> records = existing.getRecords();
            students = new ArrayList<>();
            initialStates = new boolean[records.size()];
            for (int i = 0; i < records.size(); i++) {
                AttendanceRecord r = records.get(i);
                students.add(new Student(r.getStudentId(), r.getStudentName(), r.getYear()));
                initialStates[i] = r.isPresent();
            }
        } else {
            courseName = getIntent().getStringExtra(EXTRA_COURSE_NAME);
            section = getIntent().getStringExtra(EXTRA_SECTION);
            date = getIntent().getStringExtra(EXTRA_DATE);
            String extraNotes = getIntent().getStringExtra(EXTRA_NOTES);
            if (extraNotes != null) {
                notes = extraNotes;
            } else {
                notes = "";
            }

            if (isBlank(courseName) || isBlank(section) || isBlank(date)) {
                Toast.makeText(this, R.string.toast_missing_session_info, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            students = repository.getStudents();
        }

        if (savedInstanceState != null) {
            boolean[] restored = savedInstanceState.getBooleanArray(STATE_PRESENT_STATES);
            if (restored != null && restored.length == students.size()) {
                initialStates = restored;
            }
        }
        if (initialStates == null) {
            initialStates = new boolean[students.size()];
        }

        ImageButton btnBack = findViewById(R.id.btnBack);
        TextView tvScreenTitle = findViewById(R.id.tvScreenTitle);
        ImageButton btnEditSessionInfo = findViewById(R.id.btnEditSessionInfo);
        tvCourseHeader = findViewById(R.id.tvCourseHeader);
        tvSectionDateHeader = findViewById(R.id.tvSectionDateHeader);
        tvPresentCount = findViewById(R.id.tvPresentCount);
        tvAbsentCount = findViewById(R.id.tvAbsentCount);
        tvRateCount = findViewById(R.id.tvRateCount);
        etSearchStudents = findViewById(R.id.etSearchStudents);
        chipAll = findViewById(R.id.chipAll);
        chipPresent = findViewById(R.id.chipPresent);
        chipAbsent = findViewById(R.id.chipAbsent);
        chipYearAll = findViewById(R.id.chipYearAll);
        chipYear1 = findViewById(R.id.chipYear1);
        chipYear2 = findViewById(R.id.chipYear2);
        chipYear3 = findViewById(R.id.chipYear3);

        Button btnMarkAllPresent = findViewById(R.id.btnMarkAllPresent);
        Button btnClearAll = findViewById(R.id.btnClearAll);
        Button btnInvertAll = findViewById(R.id.btnInvertAll);
        Button btnSaveAttendance = findViewById(R.id.btnSaveAttendance);

        if (isEditMode) {
            tvScreenTitle.setText(R.string.title_edit_attendance);
            btnSaveAttendance.setText(R.string.btn_update_attendance);
            btnEditSessionInfo.setVisibility(View.VISIBLE);
            btnEditSessionInfo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showEditSessionInfoDialog();
                }
            });
        } else {
            tvScreenTitle.setText(R.string.title_take_attendance);
            btnSaveAttendance.setText(R.string.btn_save_attendance);
            btnEditSessionInfo.setVisibility(View.GONE);
        }

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
        updateHeaderSummary();

        RecyclerView rvStudents = findViewById(R.id.rvStudents);
        rvStudents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentAttendanceAdapter(
                students,
                initialStates,
                new StudentAttendanceAdapter.OnAttendanceChangeListener() {
                    @Override
                    public void onAttendanceChanged(int present, int absent) {
                        updateCounters(present, absent);
                    }
                }
        );
        rvStudents.setAdapter(adapter);

        updateCounters(adapter.getPresentCount(), adapter.getAbsentCount());

        etSearchStudents.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applySearchAndFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        chipAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setFilterMode(StudentAttendanceAdapter.FilterMode.ALL);
            }
        });
        chipPresent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setFilterMode(StudentAttendanceAdapter.FilterMode.PRESENT);
            }
        });
        chipAbsent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setFilterMode(StudentAttendanceAdapter.FilterMode.ABSENT);
            }
        });

        chipYearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setYearFilter(0);
            }
        });
        chipYear1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setYearFilter(1);
            }
        });
        chipYear2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setYearFilter(2);
            }
        });
        chipYear3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setYearFilter(3);
            }
        });

        btnMarkAllPresent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adapter.setAll(true);
            }
        });
        btnClearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adapter.setAll(false);
            }
        });
        btnInvertAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                adapter.invertAll();
            }
        });
        btnSaveAttendance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmAndSaveAttendance();
            }
        });
    }

    private void updateHeaderSummary() {
        tvCourseHeader.setText(courseName);
        tvSectionDateHeader.setText(getString(R.string.section_date_format, section, date));
    }

    private void setFilterMode(StudentAttendanceAdapter.FilterMode mode) {
        this.filterMode = mode;
        styleChip(chipAll, mode == StudentAttendanceAdapter.FilterMode.ALL);
        styleChip(chipPresent, mode == StudentAttendanceAdapter.FilterMode.PRESENT);
        styleChip(chipAbsent, mode == StudentAttendanceAdapter.FilterMode.ABSENT);
        applySearchAndFilter();
    }

    private void setYearFilter(int year) {
        this.selectedYearFilter = year;
        styleChip(chipYearAll, year == 0);
        styleChip(chipYear1, year == 1);
        styleChip(chipYear2, year == 2);
        styleChip(chipYear3, year == 3);
        applySearchAndFilter();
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

    private void applySearchAndFilter() {
        if (adapter != null) {
            adapter.filter(etSearchStudents.getText().toString(), filterMode, selectedYearFilter);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (adapter != null) {
            outState.putBooleanArray(STATE_PRESENT_STATES, adapter.getStates());
        }
    }

    private void updateCounters(int present, int absent) {
        int total = present + absent;
        double rate;
        if (total == 0) {
            rate = 0.0;
        } else {
            rate = (present * 100.0) / total;
        }
        tvPresentCount.setText(String.valueOf(present));
        tvAbsentCount.setText(String.valueOf(absent));
        tvRateCount.setText(String.format(Locale.US, "%.0f%%", rate));
    }

    private void showEditSessionInfoDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_session_info, null);
        final EditText etCourse = view.findViewById(R.id.etEditCourse);
        final EditText etSection = view.findViewById(R.id.etEditSection);
        final EditText etDate = view.findViewById(R.id.etEditDate);
        final EditText etNotes = view.findViewById(R.id.etEditNotes);
        Button btnCancel = view.findViewById(R.id.btnDialogCancel);
        Button btnSave = view.findViewById(R.id.btnDialogSave);

        etCourse.setText(courseName);
        etSection.setText(section);
        etDate.setText(date);
        etNotes.setText(notes);

        final AlertDialog dialog = DarkDialogHelper.createCustomDialog(this, view);
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String newCourse = etCourse.getText().toString().trim();
                String newSection = etSection.getText().toString().trim();
                String newDate = etDate.getText().toString().trim();
                String newNotes = etNotes.getText().toString().trim();

                if (newCourse.isEmpty()) {
                    etCourse.setError(getString(R.string.error_required));
                    etCourse.requestFocus();
                    return;
                }
                if (newSection.isEmpty()) {
                    etSection.setError(getString(R.string.error_required));
                    etSection.requestFocus();
                    return;
                }
                if (!AttendanceRepository.isValidDate(newDate)) {
                    etDate.setError(getString(R.string.error_invalid_date));
                    etDate.requestFocus();
                    return;
                }

                courseName = newCourse;
                section = newSection;
                date = newDate;
                notes = newNotes;
                updateHeaderSummary();
                Toast.makeText(TakeAttendanceActivity.this, R.string.toast_session_info_updated, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        dialog.show();
    }

    private void confirmAndSaveAttendance() {
        int present = adapter.getPresentCount();
        int absent = adapter.getAbsentCount();
        int total = students.size();

        int titleRes = isEditMode ? R.string.dialog_update_attendance_title : R.string.dialog_save_attendance_title;
        int posRes = isEditMode ? R.string.action_update : R.string.action_save;
        String message = getString(
                R.string.dialog_save_attendance_message,
                courseName,
                section,
                date,
                present,
                absent,
                total
        );

        DarkDialogHelper.showConfirm(
                this,
                getString(titleRes),
                message,
                getString(posRes),
                getString(R.string.action_cancel),
                false,
                new Runnable() {
                    @Override
                    public void run() {
                        saveSessionAndNavigate();
                    }
                }
        );
    }

    private void saveSessionAndNavigate() {
        boolean[] states = adapter.getStates();
        List<AttendanceRecord> records = new ArrayList<>();
        for (int i = 0; i < students.size(); i++) {
            Student student = students.get(i);
            records.add(new AttendanceRecord(student.getId(), student.getName(), student.getYear(), states[i]));
        }

        if (isEditMode) {
            repository.updateSession(editSessionId, courseName, section, date, sessionTime, notes, records);
            Toast.makeText(
                    this,
                    getString(R.string.toast_attendance_updated, adapter.getPresentCount(), students.size()),
                    Toast.LENGTH_SHORT
            ).show();
            finish();
        } else {
            String currentTime = new SimpleDateFormat("hh:mm a", Locale.US).format(new Date());
            repository.saveSession(courseName, section, date, currentTime, notes, records);
            Toast.makeText(
                    this,
                    getString(R.string.toast_attendance_saved, adapter.getPresentCount(), students.size()),
                    Toast.LENGTH_SHORT
            ).show();
            Intent intent = new Intent(this, HistoryActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
