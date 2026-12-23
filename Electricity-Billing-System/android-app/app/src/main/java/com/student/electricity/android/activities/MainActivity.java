package com.student.electricity.android.activities;

import android.os.Bundle;
import android.view.Menu;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.student.electricity.android.R;
import com.student.electricity.android.fragments.ModuleHostFragment;

/**
 * Main responsive Activity hosting BottomNavigationView and all 10 feature fragments
 * (Dashboard, Customers, Meter Readings, Bill Calculator, Bill History, Payment History,
 * PDF Bills, Notifications, Settings, User Profile).
 */
public class MainActivity extends AppCompatActivity {
    private static final int CONTAINER_ID = 0x7f090001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getColor(R.color.graphite_main_bg));

        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setTitle("EBMS V3.0 • Graphite Luxe");
        toolbar.setBackgroundColor(getColor(R.color.graphite_sidebar_bg));
        toolbar.setTitleTextColor(getColor(R.color.text_primary));

        FrameLayout container = new FrameLayout(this);
        container.setId(CONTAINER_ID);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        container.setLayoutParams(lp);

        BottomNavigationView bottomNav = new BottomNavigationView(this);
        bottomNav.setBackgroundColor(getColor(R.color.graphite_sidebar_bg));
        Menu m = bottomNav.getMenu();
        m.add(0, 1, 0, "Dashboard");
        m.add(0, 2, 1, "Customers");
        m.add(0, 3, 2, "Calculator");
        m.add(0, 4, 3, "Bills & PDF");
        m.add(0, 5, 4, "More");

        bottomNav.setOnItemSelectedListener(item -> {
            String screen = switch (item.getItemId()) {
                case 1 -> "DASHBOARD";
                case 2 -> "CUSTOMERS";
                case 3 -> "CALCULATOR";
                case 4 -> "BILLS";
                default -> "MORE";
            };
            switchFragment(ModuleHostFragment.newInstance(screen,
                    getIntent().getStringExtra("username"),
                    getIntent().getStringExtra("role")));
            return true;
        });

        root.addView(toolbar);
        root.addView(container);
        root.addView(bottomNav);
        setContentView(root);

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(1);
        }
    }

    public void switchFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(CONTAINER_ID, fragment)
                .commit();
    }
}
