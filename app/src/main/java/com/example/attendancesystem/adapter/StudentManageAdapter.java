package com.example.attendancesystem.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.attendancesystem.R;
import com.example.attendancesystem.data.AttendanceRepository;
import com.example.attendancesystem.model.Student;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentManageAdapter extends RecyclerView.Adapter<StudentManageAdapter.ViewHolder> {

    public interface OnStudentActionListener {
        void onEditStudent(Student student);
        void onDeleteStudent(Student student);
    }

    private final List<Student> students = new ArrayList<>();
    private final AttendanceRepository repository;
    private final OnStudentActionListener listener;

    public StudentManageAdapter(
            List<Student> initialStudents,
            AttendanceRepository repository,
            OnStudentActionListener listener
    ) {
        if (initialStudents != null) {
            this.students.addAll(initialStudents);
        }
        this.repository = repository;
        this.listener = listener;
    }

    public void updateData(List<Student> updated) {
        students.clear();
        if (updated != null) {
            students.addAll(updated);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student_manage, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Student student = students.get(position);
        Context context = holder.itemView.getContext();

        holder.tvStudentName.setText(student.getName());
        holder.tvStudentId.setText(context.getString(
                R.string.student_id_year_format,
                student.getId(),
                student.getYear()
        ));

        double rate = repository.getStudentAttendanceRate(student.getId());
        if (rate < 0) {
            holder.tvAttendanceRate.setText(R.string.rate_na);
            holder.tvAttendanceRate.setBackgroundResource(R.drawable.bg_badge_neutral);
            holder.tvAttendanceRate.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        } else {
            holder.tvAttendanceRate.setText(String.format(Locale.US, "%.0f%%", rate));
            if (rate >= 75.0) {
                holder.tvAttendanceRate.setBackgroundResource(R.drawable.bg_badge_present);
                holder.tvAttendanceRate.setTextColor(ContextCompat.getColor(context, R.color.present_text));
            } else {
                holder.tvAttendanceRate.setBackgroundResource(R.drawable.bg_badge_absent);
                holder.tvAttendanceRate.setTextColor(ContextCompat.getColor(context, R.color.absent_text));
            }
        }

        holder.btnEditStudent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onEditStudent(student);
                }
            }
        });

        holder.btnDeleteStudent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onDeleteStudent(student);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvStudentName;
        final TextView tvStudentId;
        final TextView tvAttendanceRate;
        final ImageButton btnEditStudent;
        final ImageButton btnDeleteStudent;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvStudentId = itemView.findViewById(R.id.tvStudentId);
            tvAttendanceRate = itemView.findViewById(R.id.tvAttendanceRate);
            btnEditStudent = itemView.findViewById(R.id.btnEditStudent);
            btnDeleteStudent = itemView.findViewById(R.id.btnDeleteStudent);
        }
    }
}
