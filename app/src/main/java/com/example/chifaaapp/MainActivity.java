package com.example.chifaaapp;

import android.os.Bundle;
import android.view.View;
import com.example.chifaaapp.safety.SafetyLauncher;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        findViewById(R.id.open_directory).setOnClickListener(v -> startActivity(new android.content.Intent(this,
                com.example.chifaaapp.directory.DirectoryActivity.class)));
        findViewById(R.id.open_staff).setOnClickListener(v -> startActivity(new android.content.Intent(this,
                com.example.chifaaapp.safety.SafetySession.isOpen() ? com.example.chifaaapp.staff.StaffHomeActivity.class
                : com.example.chifaaapp.staff.StaffLoginActivity.class)));
        findViewById(R.id.open_review).setOnClickListener(v -> SafetyLauncher.open(this,
                com.example.chifaaapp.clinicalreview.ContentListActivity.class));
        findViewById(R.id.open_safety).setOnClickListener(v -> SafetyLauncher.open(this));
        findViewById(R.id.open_chat).setOnClickListener(v ->
                com.example.chifaaapp.knowledge.LibraryLauncher.open(this, com.example.chifaaapp.chat.ChatHistoryActivity.class));
        findViewById(R.id.open_library).setOnClickListener(v ->
                com.example.chifaaapp.knowledge.LibraryLauncher.open(this));
        findViewById(R.id.open_patient).setOnClickListener(v -> startActivity(new android.content.Intent(
            this, com.example.chifaaapp.patient.WelcomeActivity.class)));
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    @Override protected void onResume() {
        super.onResume();
        String role=com.example.chifaaapp.safety.SafetySession.role();
        findViewById(R.id.open_review).setVisibility(SafetyLauncher.available() &&
                ("Content team".equals(role)||"Clinical reviewer".equals(role)) ? View.VISIBLE : View.GONE);
        findViewById(R.id.open_safety).setVisibility(SafetyLauncher.available() && "Safety reviewer".equals(role) ? View.VISIBLE : View.GONE);
    }
}
