package com.example.attendancesystem.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.attendancesystem.R;
import com.example.attendancesystem.model.Student;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class StudentAttendanceAdapter extends RecyclerView.Adapter<StudentAttendanceAdapter.ViewHolder> {

    public enum FilterMode {
        ALL,
        PRESENT,
        ABSENT
    }

    public interface OnAttendanceChangeListener {
        void onAttendanceChanged(int present, int absent);
    }

    private final List<Student> allStudents;
    private final boolean[] presentStates;
    private final List<Integer> visibleIndices = new ArrayList<>();
    private final OnAttendanceChangeListener listener;

    private String currentQuery = "";
    private FilterMode currentFilter = FilterMode.ALL;
    private int currentYear = 0;

    public StudentAttendanceAdapter(
            List<Student> students,
            boolean[] presentStates,
            OnAttendanceChangeListener listener
    ) {
        this.allStudents = students;
        this.presentStates = presentStates;
        this.listener = listener;
        rebuildVisibleIndices();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_attendance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final ViewHolder holder, int position) {
        int masterIndex = visibleIndices.get(position);
        Student student = allStudents.get(masterIndex);
        Context context = holder.itemView.getContext();

        holder.tvStudentName.setText(student.getName());
        holder.tvStudentId.setText(context.getString(
                R.string.student_id_year_format,
                student.getId(),
                student.getYear()
        ));

        // نلغي الـ Listener القديم قبل تغيير حالة الـ CheckBox لتجنب أخطاء إعادة التدوير في RecyclerView
        holder.checkBox.setOnCheckedChangeListener(null);
        boolean isPresent = presentStates[masterIndex];
        holder.checkBox.setChecked(isPresent);
        updateStatusBadge(holder.tvStatusBadge, isPresent);

        holder.checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean checked) {
                int adapterPos = holder.getBindingAdapterPosition();
                if (adapterPos == RecyclerView.NO_POSITION) {
                    return;
                }
                int idx = visibleIndices.get(adapterPos);
                presentStates[idx] = checked;
                updateStatusBadge(holder.tvStatusBadge, checked);
                notifyCountsChanged();
                if (currentFilter != FilterMode.ALL) {
                    rebuildVisibleIndices();
                    notifyDataSetChanged();
                }
            }
        });

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                holder.checkBox.toggle();
            }
        });
    }

    private void updateStatusBadge(TextView badge, boolean isPresent) {
        Context context = badge.getContext();
        if (isPresent) {
            badge.setText(R.string.status_present);
            badge.setBackgroundResource(R.drawable.bg_badge_present);
            badge.setTextColor(ContextCompat.getColor(context, R.color.present_text));
        } else {
            badge.setText(R.string.status_absent);
            badge.setBackgroundResource(R.drawable.bg_badge_absent);
            badge.setTextColor(ContextCompat.getColor(context, R.color.absent_text));
        }
    }

    @Override
    public int getItemCount() {
        return visibleIndices.size();
    }

    public void filter(String query, FilterMode mode, int year) {
        if (query != null) {
            this.currentQuery = query.trim().toLowerCase(Locale.US);
        } else {
            this.currentQuery = "";
        }
        if (mode != null) {
            this.currentFilter = mode;
        } else {
            this.currentFilter = FilterMode.ALL;
        }
        this.currentYear = year;
        rebuildVisibleIndices();
        notifyDataSetChanged();
    }

    private void rebuildVisibleIndices() {
        visibleIndices.clear();
        for (int i = 0; i < allStudents.size(); i++) {
            Student s = allStudents.get(i);
            boolean isPresent = presentStates[i];

            if (currentYear > 0 && s.getYear() != currentYear) {
                continue;
            }
            if (currentFilter == FilterMode.PRESENT && !isPresent) {
                continue;
            }
            if (currentFilter == FilterMode.ABSENT && isPresent) {
                continue;
            }
            if (!currentQuery.isEmpty()) {
                boolean matchesName = s.getName().toLowerCase(Locale.US).contains(currentQuery);
                boolean matchesId = s.getId().toLowerCase(Locale.US).contains(currentQuery);
                if (!matchesName && !matchesId) {
                    continue;
                }
            }
            visibleIndices.add(i);
        }
    }

    public void setAll(boolean present) {
        Arrays.fill(presentStates, present);
        rebuildVisibleIndices();
        notifyDataSetChanged();
        notifyCountsChanged();
    }

    public void invertAll() {
        for (int i = 0; i < presentStates.length; i++) {
            presentStates[i] = !presentStates[i];
        }
        rebuildVisibleIndices();
        notifyDataSetChanged();
        notifyCountsChanged();
    }

    public int getPresentCount() {
        int count = 0;
        for (boolean state : presentStates) {
            if (state) {
                count++;
            }
        }
        return count;
    }

    public int getAbsentCount() {
        return presentStates.length - getPresentCount();
    }

    public boolean[] getStates() {
        return presentStates;
    }

    private void notifyCountsChanged() {
        if (listener != null) {
            listener.onAttendanceChanged(getPresentCount(), getAbsentCount());
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivAvatar;
        final TextView tvStudentName;
        final TextView tvStudentId;
        final TextView tvStatusBadge;
        final CheckBox checkBox;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvStudentId = itemView.findViewById(R.id.tvStudentId);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            checkBox = itemView.findViewById(R.id.cbPresent);
        }
    }
}
