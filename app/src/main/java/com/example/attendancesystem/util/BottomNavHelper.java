package com.example.attendancesystem.util;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.attendancesystem.HistoryActivity;
import com.example.attendancesystem.MainActivity;
import com.example.attendancesystem.ManageStudentsActivity;
import com.example.attendancesystem.R;
import com.example.attendancesystem.TakeAttendanceActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BottomNavHelper {

    public enum Tab {
        HOME,
        ATTEND,
        STUDENTS,
        HISTORY
    }

    private BottomNavHelper() {
    }

    public static void setup(final Activity activity, final Tab activeTab) {
        View navHome = activity.findViewById(R.id.navHome);
        View navAttend = activity.findViewById(R.id.navAttend);
        View navStudents = activity.findViewById(R.id.navStudents);
        View navHistory = activity.findViewById(R.id.navHistory);

        if (navHome == null || navAttend == null || navStudents == null || navHistory == null) {
            return;
        }

        styleTab(activity, navHome, R.id.ivNavHome, R.id.tvNavHome, activeTab == Tab.HOME);
        styleTab(activity, navAttend, R.id.ivNavAttend, R.id.tvNavAttend, activeTab == Tab.ATTEND);
        styleTab(activity, navStudents, R.id.ivNavStudents, R.id.tvNavStudents, activeTab == Tab.STUDENTS);
        styleTab(activity, navHistory, R.id.ivNavHistory, R.id.tvNavHistory, activeTab == Tab.HISTORY);

        navHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (activeTab == Tab.HOME) {
                    return;
                }
                Intent intent = new Intent(activity, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
            }
        });

        navAttend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                Intent intent = new Intent(activity, TakeAttendanceActivity.class);
                intent.putExtra(TakeAttendanceActivity.EXTRA_COURSE_NAME,
                        activity.getString(R.string.quick_session_course));
                intent.putExtra(TakeAttendanceActivity.EXTRA_SECTION,
                        activity.getString(R.string.quick_session_section));
                intent.putExtra(TakeAttendanceActivity.EXTRA_DATE, today);
                intent.putExtra(TakeAttendanceActivity.EXTRA_NOTES, "");
                activity.startActivity(intent);
            }
        });

        navStudents.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (activeTab == Tab.STUDENTS) {
                    return;
                }
                Intent intent = new Intent(activity, ManageStudentsActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
            }
        });

        navHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (activeTab == Tab.HISTORY) {
                    return;
                }
                Intent intent = new Intent(activity, HistoryActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.overridePendingTransition(0, 0);
            }
        });
    }

    private static void styleTab(
            Activity activity,
            View container,
            int iconId,
            int labelId,
            boolean isActive
    ) {
        ImageView icon = container.findViewById(iconId);
        TextView label = container.findViewById(labelId);

        int activeColor = ContextCompat.getColor(activity, R.color.white);
        int inactiveColor = ContextCompat.getColor(activity, R.color.nav_inactive);

        if (isActive) {
            container.setBackgroundResource(R.drawable.bg_nav_active_pill);
            icon.setColorFilter(activeColor);
            label.setTextColor(activeColor);
            label.setTypeface(null, Typeface.BOLD);
        } else {
            container.setBackground(null);
            icon.setColorFilter(inactiveColor);
            label.setTextColor(inactiveColor);
            label.setTypeface(null, Typeface.NORMAL);
        }
    }
}
