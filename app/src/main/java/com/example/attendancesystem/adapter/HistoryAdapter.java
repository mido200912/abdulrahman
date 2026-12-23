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
import com.example.attendancesystem.model.AttendanceSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    public interface OnSessionActionListener {
        void onSessionClick(AttendanceSession session);
        void onEditSession(AttendanceSession session);
        void onDeleteSession(AttendanceSession session);
    }

    private final List<AttendanceSession> sessions = new ArrayList<>();
    private final OnSessionActionListener listener;

    public HistoryAdapter(List<AttendanceSession> initialSessions, OnSessionActionListener listener) {
        if (initialSessions != null) {
            this.sessions.addAll(initialSessions);
        }
        this.listener = listener;
    }

    public void updateData(List<AttendanceSession> updatedSessions) {
        sessions.clear();
        if (updatedSessions != null) {
            sessions.addAll(updatedSessions);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history_session, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final AttendanceSession session = sessions.get(position);
        Context context = holder.itemView.getContext();

        holder.tvCourseName.setText(session.getCourseName());
        String time = session.getTime();
        if (time != null && !time.isEmpty()) {
            holder.tvSectionDate.setText(context.getString(
                    R.string.section_date_time_format,
                    session.getSection(),
                    session.getDate(),
                    time
            ));
        } else {
            holder.tvSectionDate.setText(context.getString(
                    R.string.section_date_format,
                    session.getSection(),
                    session.getDate()
            ));
        }

        String notes = session.getNotes();
        if (notes != null && !notes.isEmpty()) {
            holder.tvNotesPreview.setText(notes);
            holder.tvNotesPreview.setVisibility(View.VISIBLE);
        } else {
            holder.tvNotesPreview.setVisibility(View.GONE);
        }

        int present = session.getPresentCount();
        int total = session.getTotalCount();
        holder.tvRatio.setText(context.getString(R.string.ratio_present, present, total));

        double pct = session.getAttendancePercentage();
        holder.tvPercentageBadge.setText(String.format(Locale.US, "%.0f%%", pct));
        if (pct >= 75.0) {
            holder.tvPercentageBadge.setBackgroundResource(R.drawable.bg_badge_present);
            holder.tvPercentageBadge.setTextColor(ContextCompat.getColor(context, R.color.present_text));
        } else {
            holder.tvPercentageBadge.setBackgroundResource(R.drawable.bg_badge_absent);
            holder.tvPercentageBadge.setTextColor(ContextCompat.getColor(context, R.color.absent_text));
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onSessionClick(session);
                }
            }
        });

        holder.btnEditSession.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onEditSession(session);
                }
            }
        });

        holder.btnDeleteSession.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onDeleteSession(session);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvCourseName;
        final TextView tvSectionDate;
        final TextView tvNotesPreview;
        final TextView tvRatio;
        final TextView tvPercentageBadge;
        final ImageButton btnEditSession;
        final ImageButton btnDeleteSession;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCourseName = itemView.findViewById(R.id.tvCourseName);
            tvSectionDate = itemView.findViewById(R.id.tvSectionDate);
            tvNotesPreview = itemView.findViewById(R.id.tvNotesPreview);
            tvRatio = itemView.findViewById(R.id.tvRatio);
            tvPercentageBadge = itemView.findViewById(R.id.tvPercentageBadge);
            btnEditSession = itemView.findViewById(R.id.btnEditSession);
            btnDeleteSession = itemView.findViewById(R.id.btnDeleteSession);
        }
    }
}
