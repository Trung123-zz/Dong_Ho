package com.example.dong_ho;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN_TAB = "extra_open_tab";
    public static final int TAB_WORLD_CLOCK = 0;
    public static final int TAB_ALARM = 1;
    public static final int TAB_STOPWATCH = 2;

    private ViewPager2 viewPager;
    private BottomNavigationView bottomNavigation;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // Permission result handled silently; alarms still work via service
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View mainRoot = findViewById(R.id.main);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        viewPager = findViewById(R.id.viewPager);

        ViewCompat.setOnApplyWindowInsetsListener(mainRoot, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            bottomNavigation.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        ViewPagerAdapter adapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(adapter);
        viewPager.setOffscreenPageLimit(2);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_world_clock) {
                viewPager.setCurrentItem(TAB_WORLD_CLOCK, true);
                return true;
            } else if (itemId == R.id.nav_alarm) {
                viewPager.setCurrentItem(TAB_ALARM, true);
                return true;
            } else if (itemId == R.id.nav_stopwatch) {
                viewPager.setCurrentItem(TAB_STOPWATCH, true);
                return true;
            }
            return false;
        });

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                int targetId = R.id.nav_world_clock;
                if (position == TAB_ALARM) {
                    targetId = R.id.nav_alarm;
                } else if (position == TAB_STOPWATCH) {
                    targetId = R.id.nav_stopwatch;
                }
                if (bottomNavigation.getSelectedItemId() != targetId) {
                    bottomNavigation.setSelectedItemId(targetId);
                }
            }
        });

        requestNotificationPermissionIfNeeded();
        handleIntentTab(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntentTab(intent);
    }

    private void handleIntentTab(Intent intent) {
        if (intent != null && intent.hasExtra(EXTRA_OPEN_TAB)) {
            int tabIndex = intent.getIntExtra(EXTRA_OPEN_TAB, TAB_WORLD_CLOCK);
            if (tabIndex >= 0 && tabIndex <= 2) {
                viewPager.setCurrentItem(tabIndex, false);
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }
}
