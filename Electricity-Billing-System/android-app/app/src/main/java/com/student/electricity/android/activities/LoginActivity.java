package com.student.electricity.android.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.student.electricity.android.R;
import com.student.electricity.android.services.MobileApiClient;
import org.json.JSONObject;

/**
 * Screen 2: Secure Login Screen supporting online backend auth and offline academic mode.
 */
public class LoginActivity extends AppCompatActivity {
    private final MobileApiClient apiClient = new MobileApiClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(64, 120, 64, 64);
        root.setBackgroundColor(getColor(R.color.graphite_main_bg));

        TextView header = new TextView(this);
        header.setText("Sign In to EBMS V3.0");
        header.setTextSize(24f);
        header.setTextColor(getColor(R.color.text_primary));

        EditText userField = new EditText(this);
        userField.setHint("Username (admin / staff / customer)");
        userField.setTextColor(getColor(R.color.text_primary));
        userField.setHintTextColor(getColor(R.color.text_secondary));

        EditText passField = new EditText(this);
        passField.setHint("Password");
        passField.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passField.setTextColor(getColor(R.color.text_primary));
        passField.setHintTextColor(getColor(R.color.text_secondary));

        MaterialButton loginBtn = new MaterialButton(this);
        loginBtn.setText("Sign In (Online)");
        loginBtn.setBackgroundColor(getColor(R.color.emerald_primary));
        loginBtn.setTextColor(getColor(R.color.graphite_main_bg));

        MaterialButton offlineBtn = new MaterialButton(this);
        offlineBtn.setText("Continue Offline (Local SQLite)");
        offlineBtn.setBackgroundColor(getColor(R.color.gold_secondary));
        offlineBtn.setTextColor(getColor(R.color.graphite_main_bg));

        TextView status = new TextView(this);
        status.setTextColor(getColor(R.color.danger_coral));

        loginBtn.setOnClickListener(v -> new Thread(() -> {
            try {
                JSONObject res = apiClient.login(userField.getText().toString(), passField.getText().toString());
                runOnUiThread(() -> openMain(res.optString("username", "User"), res.optString("role", "STAFF")));
            } catch (Exception ex) {
                runOnUiThread(() -> status.setText("Login failed: " + ex.getMessage()));
            }
        }).start());

        offlineBtn.setOnClickListener(v -> openMain("Offline User", "STAFF"));

        root.addView(header);
        root.addView(userField);
        root.addView(passField);
        root.addView(loginBtn);
        root.addView(offlineBtn);
        root.addView(status);
        setContentView(root);
    }

    private void openMain(String username, String role) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("username", username);
        i.putExtra("role", role);
        startActivity(i);
        finish();
    }
}
