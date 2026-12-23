package com.example.attendancesystem;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.attendancesystem.adapter.HistoryAdapter;
import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.model.AttendanceSession;
import com.example.attendancesystem.util.BottomNavHelper;
import com.example.attendancesystem.util.DarkDialogHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private AttendanceRepository repository;
    private HistoryAdapter adapter;
    private TextView tvSessionCount;
    private EditText etSearchSessions;
    private RecyclerView rvHistory;
    private View layoutEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        repository = AttendanceRepository.getInstance();
        tvSessionCount = findViewById(R.id.tvSessionCount);
        etSearchSessions = findViewById(R.id.etSearchSessions);
        rvHistory = findViewById(R.id.rvHistory);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));

        adapter = new HistoryAdapter(
                repository.getSessions(),
                new HistoryAdapter.OnSessionActionListener() {
                    @Override
                    public void onSessionClick(AttendanceSession session) {
                        Intent intent = new Intent(HistoryActivity.this, SessionDetailsActivity.class);
                        intent.putExtra(SessionDetailsActivity.EXTRA_SESSION_ID, session.getId());
                        startActivity(intent);
                    }

                    @Override
                    public void onEditSession(AttendanceSession session) {
                        Intent intent = new Intent(HistoryActivity.this, TakeAttendanceActivity.class);
                        intent.putExtra(TakeAttendanceActivity.EXTRA_EDIT_SESSION_ID, session.getId());
                        startActivity(intent);
                    }

                    @Override
                    public void onDeleteSession(AttendanceSession session) {
                        confirmDeleteSession(session);
                    }
                }
        );
        rvHistory.setAdapter(adapter);

        etSearchSessions.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshHistory();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        BottomNavHelper.setup(this, BottomNavHelper.Tab.HISTORY);
        refreshHistory();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHistory();
    }

    private void refreshHistory() {
        String query = etSearchSessions.getText().toString().trim().toLowerCase(Locale.US);
        List<AttendanceSession> all = repository.getSessions();
        tvSessionCount.setText(getString(R.string.sessions_count_pill, all.size()));

        List<AttendanceSession> filtered = new ArrayList<>();
        for (AttendanceSession session : all) {
            if (query.isEmpty()
                    || session.getCourseName().toLowerCase(Locale.US).contains(query)
                    || session.getSection().toLowerCase(Locale.US).contains(query)
                    || session.getDate().toLowerCase(Locale.US).contains(query)
                    || session.getNotes().toLowerCase(Locale.US).contains(query)) {
                filtered.add(session);
            }
        }

        adapter.updateData(filtered);
        if (filtered.isEmpty()) {
            rvHistory.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            rvHistory.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    private void confirmDeleteSession(final AttendanceSession session) {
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
                new Runnable() {
                    @Override
                    public void run() {
                        if (repository.deleteSession(session.getId())) {
                            refreshHistory();
                            Toast.makeText(HistoryActivity.this, R.string.toast_session_deleted, Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }
}
