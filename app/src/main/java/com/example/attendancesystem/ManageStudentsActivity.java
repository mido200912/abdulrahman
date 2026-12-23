package com.example.attendancesystem;

import android.net.Uri;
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

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.attendancesystem.adapter.StudentManageAdapter;
import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.model.Student;
import com.example.attendancesystem.util.BottomNavHelper;
import com.example.attendancesystem.util.DarkDialogHelper;
import com.example.attendancesystem.util.StudentFileImporter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class ManageStudentsActivity extends AppCompatActivity {

    private static final Pattern STUDENT_ID_PATTERN =
            Pattern.compile("^[A-Za-z0-9][A-Za-z0-9-]{2,19}$");

    private AttendanceRepository repository;
    private StudentManageAdapter adapter;
    private TextView tvStudentCountBadge;
    private EditText etSearchStudents;
    private RecyclerView rvStudentsManage;
    private View layoutEmpty;
    private int selectedYearFilter = 0;
    private TextView chipYearAll;
    private TextView chipYear1;
    private TextView chipYear2;
    private TextView chipYear3;

    private final ActivityResultLauncher<String[]> importFileLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.OpenDocument(),
                    new ActivityResultCallback<Uri>() {
                        @Override
                        public void onActivityResult(Uri uri) {
                            importStudentsFromFile(uri);
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_students);

        repository = AttendanceRepository.getInstance();

        tvStudentCountBadge = findViewById(R.id.tvStudentCountBadge);
        etSearchStudents = findViewById(R.id.etSearchStudents);
        rvStudentsManage = findViewById(R.id.rvStudentsManage);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        chipYearAll = findViewById(R.id.chipYearAll);
        chipYear1 = findViewById(R.id.chipYear1);
        chipYear2 = findViewById(R.id.chipYear2);
        chipYear3 = findViewById(R.id.chipYear3);
        ImageButton btnAddStudent = findViewById(R.id.btnAddStudent);
        ImageButton btnImportStudentsExcel = findViewById(R.id.btnImportStudentsExcel);

        rvStudentsManage.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentManageAdapter(
                repository.getStudents(),
                repository,
                new StudentManageAdapter.OnStudentActionListener() {
                    @Override
                    public void onEditStudent(Student student) {
                        showStudentFormDialog(student);
                    }

                    @Override
                    public void onDeleteStudent(Student student) {
                        confirmDeleteStudent(student);
                    }
                }
        );
        rvStudentsManage.setAdapter(adapter);

        etSearchStudents.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshList();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        btnAddStudent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showStudentFormDialog(null);
            }
        });

        btnImportStudentsExcel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                importFileLauncher.launch(new String[]{
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "text/csv",
                        "text/comma-separated-values",
                        "application/csv",
                        "text/plain",
                        "*/*"
                });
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

        BottomNavHelper.setup(this, BottomNavHelper.Tab.STUDENTS);
        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private void setYearFilter(int year) {
        selectedYearFilter = year;
        styleYearChip(chipYearAll, year == 0);
        styleYearChip(chipYear1, year == 1);
        styleYearChip(chipYear2, year == 2);
        styleYearChip(chipYear3, year == 3);
        refreshList();
    }

    private void styleYearChip(TextView chip, boolean active) {
        if (active) {
            chip.setBackgroundResource(R.drawable.bg_chip_active);
            chip.setTextColor(ContextCompat.getColor(this, R.color.btn_primary_text));
        } else {
            chip.setBackgroundResource(R.drawable.bg_chip_inactive);
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void refreshList() {
        String query = etSearchStudents.getText().toString().trim().toLowerCase(Locale.US);
        List<Student> all = repository.getStudents();
        tvStudentCountBadge.setText(String.valueOf(all.size()));

        List<Student> filtered = new ArrayList<>();
        for (Student s : all) {
            if (selectedYearFilter > 0 && s.getYear() != selectedYearFilter) {
                continue;
            }
            if (query.isEmpty()
                    || s.getName().toLowerCase(Locale.US).contains(query)
                    || s.getId().toLowerCase(Locale.US).contains(query)) {
                filtered.add(s);
            }
        }
        adapter.updateData(filtered);
        boolean empty = filtered.isEmpty();
        if (empty) {
            rvStudentsManage.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            rvStudentsManage.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    private void showStudentFormDialog(final Student existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_student_form, null);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        final EditText etName = view.findViewById(R.id.etStudentName);
        final EditText etId = view.findViewById(R.id.etStudentId);
        final TextView dlgYear1 = view.findViewById(R.id.chipYear1);
        final TextView dlgYear2 = view.findViewById(R.id.chipYear2);
        final TextView dlgYear3 = view.findViewById(R.id.chipYear3);
        Button btnCancel = view.findViewById(R.id.btnDialogCancel);
        Button btnSave = view.findViewById(R.id.btnDialogSave);

        final boolean isEdit = existing != null;
        final int[] chosenYear = new int[1];
        if (isEdit) {
            chosenYear[0] = existing.getYear();
            tvTitle.setText(R.string.dialog_edit_student_title);
            btnSave.setText(R.string.action_update);
            etName.setText(existing.getName());
            etId.setText(existing.getId());
        } else {
            if (selectedYearFilter > 0) {
                chosenYear[0] = selectedYearFilter;
            } else {
                chosenYear[0] = 1;
            }
            tvTitle.setText(R.string.dialog_add_student_title);
            btnSave.setText(R.string.action_add);
        }

        final Runnable refreshDialogYears = new Runnable() {
            @Override
            public void run() {
                styleYearChip(dlgYear1, chosenYear[0] == 1);
                styleYearChip(dlgYear2, chosenYear[0] == 2);
                styleYearChip(dlgYear3, chosenYear[0] == 3);
            }
        };
        refreshDialogYears.run();

        dlgYear1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chosenYear[0] = 1;
                refreshDialogYears.run();
            }
        });
        dlgYear2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chosenYear[0] = 2;
                refreshDialogYears.run();
            }
        });
        dlgYear3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chosenYear[0] = 3;
                refreshDialogYears.run();
            }
        });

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
                String name = etName.getText().toString().trim();
                String id = etId.getText().toString().trim();

                if (name.length() < 2 || name.length() > 50) {
                    etName.setError(getString(R.string.error_invalid_student_name));
                    etName.requestFocus();
                    return;
                }
                if (!STUDENT_ID_PATTERN.matcher(id).matches()) {
                    etId.setError(getString(R.string.error_invalid_student_id));
                    etId.requestFocus();
                    return;
                }

                if (isEdit) {
                    if (repository.isStudentIdTakenExcluding(id, existing.getId())) {
                        etId.setError(getString(R.string.error_duplicate_student_id));
                        etId.requestFocus();
                        return;
                    }
                    if (repository.updateStudent(existing.getId(), id, name, chosenYear[0])) {
                        refreshList();
                        Toast.makeText(
                                ManageStudentsActivity.this,
                                getString(R.string.toast_student_updated, name),
                                Toast.LENGTH_SHORT
                        ).show();
                        dialog.dismiss();
                    } else {
                        etId.setError(getString(R.string.error_duplicate_student_id));
                        etId.requestFocus();
                    }
                } else {
                    if (repository.isStudentIdTaken(id)) {
                        etId.setError(getString(R.string.error_duplicate_student_id));
                        etId.requestFocus();
                        return;
                    }
                    if (repository.addStudent(id, name, chosenYear[0])) {
                        refreshList();
                        Toast.makeText(
                                ManageStudentsActivity.this,
                                getString(R.string.toast_student_added, name, repository.getStudentCount()),
                                Toast.LENGTH_SHORT
                        ).show();
                        dialog.dismiss();
                    } else {
                        etId.setError(getString(R.string.error_duplicate_student_id));
                        etId.requestFocus();
                    }
                }
            }
        });

        dialog.show();
    }

    private void confirmDeleteStudent(final Student student) {
        DarkDialogHelper.showConfirm(
                this,
                getString(R.string.dialog_delete_student_title),
                getString(R.string.dialog_delete_student_message, student.getName(), student.getId()),
                getString(R.string.action_delete),
                getString(R.string.action_cancel),
                true,
                new Runnable() {
                    @Override
                    public void run() {
                        if (repository.deleteStudent(student.getId())) {
                            refreshList();
                            Toast.makeText(
                                    ManageStudentsActivity.this,
                                    getString(R.string.toast_student_deleted, student.getName()),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
                }
        );
    }

    private void importStudentsFromFile(Uri uri) {
        if (uri == null) {
            return;
        }
        try {
            StudentFileImporter.ImportResult result =
                    StudentFileImporter.importFromUri(this, uri, repository);
            refreshList();
            Toast.makeText(
                    this,
                    getString(R.string.toast_import_success, result.getAdded()),
                    Toast.LENGTH_SHORT
            ).show();
            DarkDialogHelper.showConfirm(
                    this,
                    getString(R.string.dialog_import_result_title),
                    getString(
                            R.string.dialog_import_result_message,
                            result.getFileName(),
                            result.getAdded(),
                            result.getSkippedDuplicates(),
                            result.getInvalidRows()
                    ),
                    getString(R.string.action_ok),
                    null,
                    false,
                    null
            );
        } catch (IOException e) {
            String err;
            if (e.getMessage() != null) {
                err = e.getMessage();
            } else {
                err = getString(R.string.error_import_failed);
            }
            Toast.makeText(this, err, Toast.LENGTH_LONG).show();
            DarkDialogHelper.showConfirm(
                    this,
                    getString(R.string.dialog_import_failed_title),
                    err,
                    getString(R.string.action_ok),
                    null,
                    true,
                    null
            );
        }
    }
}
