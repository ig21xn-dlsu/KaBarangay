package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.itismob.s03.group2.KaBarangay.R;

public class DirectoryActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_directory);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.btnBackToServices).setOnClickListener(v -> finish());
        findViewById(R.id.btnCallDesk).setOnClickListener(v -> dial("8700112"));
        setupOfficialCall(R.id.officialCaptain, "+63 000 000 0001");
        setupOfficialCall(R.id.officialKagawad1, "+63 000 000 0002");
        setupOfficialCall(R.id.officialKagawad2, "+63 000 000 0003");
        setupOfficialCall(R.id.officialSecretary, "+63 000 000 0004");
        findViewById(R.id.btnEmailDesk).setOnClickListener(v -> {
            Intent email = new Intent(Intent.ACTION_SENDTO);
            email.setData(Uri.parse("mailto:hall.desk@itismob.gov.ph"));
            startActivity(email);
        });
        findViewById(R.id.navTahanan).setOnClickListener(v -> {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        });
        findViewById(R.id.navSaklolo).setOnClickListener(v -> {
            startActivity(new Intent(this, HotlineActivity.class));
        });
        findViewById(R.id.navProfile).setOnClickListener(v -> {
            startActivity(new Intent(this, ProfileActivity.class));
        });
    }

    private void setupOfficialCall(int officialViewId, String demoNumber) {
        View official = findViewById(officialViewId);
        TextView phone = official.findViewById(R.id.tvOfficialPhone);
        ImageView callButton = official.findViewById(R.id.btnOfficialCall);

        phone.setText("DEMO ONLY • " + demoNumber);
        callButton.setContentDescription("Open dialer with demo number " + demoNumber);
        callButton.setOnClickListener(v -> dial(demoNumber.replaceAll("[^+0-9]", "")));
    }

    private void dial(String number) {
        startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
    }
}