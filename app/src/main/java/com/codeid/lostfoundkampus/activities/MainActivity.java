package com.codeid.lostfoundkampus.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.fragments.HomeFragment;
import com.codeid.lostfoundkampus.fragments.InfoFragment;
import com.codeid.lostfoundkampus.fragments.MyReportsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            findViewById(R.id.bottomNav).setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment f;
            int id = item.getItemId();
            if (id == R.id.nav_my_reports) f = new MyReportsFragment();
            else if (id == R.id.nav_info) f = new InfoFragment();
            else f = new HomeFragment();
            getSupportFragmentManager().beginTransaction().replace(R.id.fragmentContainer, f).commit();
            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    public void openMyReports() {
        ((BottomNavigationView) findViewById(R.id.bottomNav)).setSelectedItemId(R.id.nav_my_reports);
    }
}
