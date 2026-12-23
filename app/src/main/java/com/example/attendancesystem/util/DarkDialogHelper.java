package com.example.attendancesystem.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.attendancesystem.R;

public class DarkDialogHelper {

    private DarkDialogHelper() {
    }

    public static AlertDialog createCustomDialog(Context context, View view) {
        return new AlertDialog.Builder(context, R.style.ThemeOverlay_AttendanceSystem_Dialog)
                .setView(view)
                .create();
    }

    public static void showConfirm(
            Context context,
            String title,
            String message,
            String positiveLabel,
            String negativeLabel,
            boolean isDanger,
            final Runnable onConfirm
    ) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_confirm, null);
        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        Button btnNeg = view.findViewById(R.id.btnDialogNegative);
        Button btnPos = view.findViewById(R.id.btnDialogPositive);

        tvTitle.setText(title);
        tvMessage.setText(message);
        btnPos.setText(positiveLabel);

        if (isDanger) {
            btnPos.setBackgroundResource(R.drawable.bg_badge_absent);
            btnPos.setTextColor(ContextCompat.getColor(context, R.color.absent_text));
        }

        final AlertDialog dialog = createCustomDialog(context, view);

        if (negativeLabel == null || negativeLabel.isEmpty()) {
            btnNeg.setVisibility(View.GONE);
        } else {
            btnNeg.setText(negativeLabel);
            btnNeg.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }

        btnPos.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (onConfirm != null) {
                    onConfirm.run();
                }
            }
        });

        dialog.show();
    }
}
