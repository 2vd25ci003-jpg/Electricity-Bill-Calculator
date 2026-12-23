package com.student.electricity.android.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.student.electricity.android.R;
import com.student.electricity.android.database.EbmsSqliteHelper;
import com.student.electricity.shared.billing.BillingEngine;
import com.student.electricity.shared.models.ConnectionType;
import com.student.electricity.shared.models.Tariff;
import com.student.electricity.shared.utilities.FormatUtils;

import java.util.List;

/**
 * Modular Material Design Fragment hosting Dashboard, Customers, Meter Readings,
 * Shared Bill Calculator, Bill History, Payment History, PDF Bills, Notifications,
 * Settings, and User Profile.
 */
public class ModuleHostFragment extends Fragment {
    private static final String ARG_SCREEN = "screen";
    private static final String ARG_USER = "user";
    private static final String ARG_ROLE = "role";

    public static ModuleHostFragment newInstance(String screen, String user, String role) {
        ModuleHostFragment f = new ModuleHostFragment();
        Bundle b = new Bundle();
        b.putString(ARG_SCREEN, screen);
        b.putString(ARG_USER, user != null ? user : "User");
        b.putString(ARG_ROLE, role != null ? role : "STAFF");
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        String screen = getArguments() != null ? getArguments().getString(ARG_SCREEN, "DASHBOARD") : "DASHBOARD";
        String user = getArguments() != null ? getArguments().getString(ARG_USER, "User") : "User";
        String role = getArguments() != null ? getArguments().getString(ARG_ROLE, "STAFF") : "STAFF";

        EbmsSqliteHelper db = new EbmsSqliteHelper(requireContext());
        ScrollView scroll = new ScrollView(requireContext());
        scroll.setBackgroundColor(requireContext().getColor(R.color.graphite_main_bg));

        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(36, 36, 36, 36);
        scroll.addView(layout);

        switch (screen) {
            case "DASHBOARD" -> buildDashboard(layout, db, user, role);
            case "CUSTOMERS" -> buildListScreen(layout, "Customer Management", db.getSummaryRows("customers", null));
            case "CALCULATOR" -> buildCalculator(layout, db);
            case "BILLS" -> buildBillsAndPayments(layout, db);
            default -> buildMoreScreen(layout, db, user, role);
        }
        return scroll;
    }

    private void buildDashboard(LinearLayout layout, EbmsSqliteHelper db, String user, String role) {
        addTitle(layout, "Dashboard • " + user + " (" + role + ")");
        addCard(layout, "Customers", String.valueOf(db.getSummaryRows("customers", null).size()), R.color.emerald_primary);
        addCard(layout, "Bills", String.valueOf(db.getSummaryRows("bills", null).size()), R.color.gold_secondary);
        addCard(layout, "Pending Sync", String.valueOf(db.getPendingSyncCount()), R.color.warning_amber);
    }

    private void buildListScreen(LinearLayout layout, String title, List<String> rows) {
        addTitle(layout, title);
        if (rows.isEmpty()) {
            addCard(layout, "Empty State", "No records found offline.", R.color.text_secondary);
            return;
        }
        for (String r : rows) {
            addCard(layout, "Record", r, R.color.emerald_primary);
        }
    }

    private void buildCalculator(LinearLayout layout, EbmsSqliteHelper db) {
        addTitle(layout, "Shared Bill Calculator (Java Core)");
        EditText prevF = new EditText(requireContext());
        prevF.setHint("Previous Reading");
        prevF.setText("100");
        prevF.setTextColor(requireContext().getColor(R.color.text_primary));

        EditText currF = new EditText(requireContext());
        currF.setHint("Current Reading");
        currF.setText("320");
        currF.setTextColor(requireContext().getColor(R.color.text_primary));

        TextView result = new TextView(requireContext());
        result.setTextColor(requireContext().getColor(R.color.ivory_highlight));
        result.setPadding(0, 24, 0, 24);

        MaterialButton calcBtn = new MaterialButton(requireContext());
        calcBtn.setText("Calculate Bill");
        calcBtn.setBackgroundColor(requireContext().getColor(R.color.emerald_primary));
        calcBtn.setTextColor(requireContext().getColor(R.color.graphite_main_bg));
        calcBtn.setOnClickListener(v -> {
            try {
                int p = Integer.parseInt(prevF.getText().toString().trim());
                int c = Integer.parseInt(currF.getText().toString().trim());
                Tariff t = db.getDefaultTariff(ConnectionType.RESIDENTIAL);
                BillingEngine.CalculationOutput out = new BillingEngine().calculate(p, c, t, 15.0, 0.0, 0.0);
                result.setText("Units: " + out.unitsConsumed() + " kWh\nEnergy: "
                        + FormatUtils.formatCurrency(out.energyCharge())
                        + "\nTotal Payable: " + FormatUtils.formatCurrency(out.totalPayable()));
            } catch (Exception ex) {
                result.setText("Error: " + ex.getMessage());
            }
        });

        layout.addView(prevF);
        layout.addView(currF);
        layout.addView(calcBtn);
        layout.addView(result);
    }

    private void buildBillsAndPayments(LinearLayout layout, EbmsSqliteHelper db) {
        buildListScreen(layout, "Bill History & PDF Bills", db.getSummaryRows("bills", null));
        buildListScreen(layout, "Payment History", db.getSummaryRows("payments", null));
    }

    private void buildMoreScreen(LinearLayout layout, EbmsSqliteHelper db, String user, String role) {
        buildListScreen(layout, "Notifications", db.getSummaryRows("notifications", null));
        addTitle(layout, "Profile & Settings");
        addCard(layout, "Signed In As", user + " • Role: " + role, R.color.gold_secondary);
        addCard(layout, "Theme", "Graphite Luxe (Material 3)", R.color.emerald_primary);
    }

    private void addTitle(LinearLayout layout, String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(18f);
        tv.setTextColor(requireContext().getColor(R.color.ivory_highlight));
        tv.setPadding(0, 16, 0, 12);
        layout.addView(tv);
    }

    private void addCard(LinearLayout layout, String label, String value, int accentColorRes) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(requireContext().getColor(R.color.graphite_card_bg));
        card.setPadding(28, 24, 28, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 18);
        card.setLayoutParams(lp);

        TextView l = new TextView(requireContext());
        l.setText(label);
        l.setTextSize(12f);
        l.setTextColor(requireContext().getColor(accentColorRes));

        TextView v = new TextView(requireContext());
        v.setText(value);
        v.setTextSize(16f);
        v.setTextColor(requireContext().getColor(R.color.text_primary));

        card.addView(l);
        card.addView(v);
        layout.addView(card);
    }
}
