package com.nirman.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.nirman.app.R;
import com.nirman.app.MainActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        TextView pill1 = findViewById(R.id.pill1).findViewById(R.id.pillLabel);
        TextView pill2 = findViewById(R.id.pill2).findViewById(R.id.pillLabel);
        TextView pill3 = findViewById(R.id.pill3).findViewById(R.id.pillLabel);
        pill1.setText(R.string.splash_card_1);
        pill2.setText(R.string.splash_card_2);
        pill3.setText(R.string.splash_card_3);

        findViewById(R.id.btnGetStarted).setOnClickListener(v -> {
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        });
    }
}