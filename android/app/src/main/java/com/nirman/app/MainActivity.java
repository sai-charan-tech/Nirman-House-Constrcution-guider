package com.nirman.app;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.nirman.app.fragments.MapFragment;
import com.nirman.app.fragments.ProfileFragment;
import com.nirman.app.fragments.ReportsFragment;
import com.nirman.app.fragments.SavedFragment;

public class MainActivity extends AppCompatActivity {

    private final Fragment mapFragment = new MapFragment();
    private final Fragment reportsFragment = new ReportsFragment();
    private final Fragment savedFragment = new SavedFragment();
    private final Fragment profileFragment = new ProfileFragment();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        if (savedInstanceState == null) {
            showFragment(mapFragment);
        }

        bottomNav.setOnItemSelectedListener(this::onNavItemSelected);
    }

    private boolean onNavItemSelected(@NonNull android.view.MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_map) {
            showFragment(mapFragment);
            return true;
        } else if (id == R.id.nav_reports) {
            showFragment(reportsFragment);
            return true;
        } else if (id == R.id.nav_saved) {
            showFragment(savedFragment);
            return true;
        } else if (id == R.id.nav_profile) {
            showFragment(profileFragment);
            return true;
        }
        return false;
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
