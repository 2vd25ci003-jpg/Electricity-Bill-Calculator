package com.student.electricity.android.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.student.electricity.android.R;

/**
 * Screen 1: Branded Graphite Luxe Splash Screen.
 */
public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(getColor(R.color.graphite_main_bg));

        TextView title = new TextView(this);
        title.setText("EBMS V3.0");
        title.setTextSize(32f);
        title.setTextColor(getColor(R.color.emerald_primary));
        title.setGravity(Gravity.CENTER);

        TextView sub = new TextView(this);
        sub.setText("Electricity Billing Management System\nGraphite Luxe Edition");
        sub.setTextSize(14f);
        sub.setTextColor(getColor(R.color.gold_secondary));
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 16, 0, 0);

        root.addView(title);
        root.addView(sub);
        setContentView(root);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }, 1200);
    }
}
