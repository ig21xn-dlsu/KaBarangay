package com.itismob.s03.group2.KaBarangay.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class ComplaintActivity extends AppCompatActivity {

    private static final String SUBMIT_LABEL = "Ipasa ang Reklamo (Submit Complaint)";

    private EditText etFirstName, etLastName, etPhone, etEmail, etIncidentDate, etDescription;
    private Spinner spComplaintType;
    private CheckBox cbDataPrivacy;
    private TextView tvCharCounter, btnBack, btnCallHotline;
    private RelativeLayout btnDatePicker;
    private LinearLayout btnUploadMedia;
    private MaterialButton btnSubmit;

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_complaint);

        sessionManager = new SessionManager(this);

        initViews();
        prefillCitizenInfo();
        setupSpinner();
        setupListeners();
    }

    private void initViews() {
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etIncidentDate = findViewById(R.id.etIncidentDate);
        etDescription = findViewById(R.id.etDescription);
        spComplaintType = findViewById(R.id.spComplaintType);
        cbDataPrivacy = findViewById(R.id.cbDataPrivacy);
        tvCharCounter = findViewById(R.id.tvCharCounter);
        btnBack = findViewById(R.id.btnBack);
        btnDatePicker = findViewById(R.id.btnDatePicker);
        btnUploadMedia = findViewById(R.id.btnUploadMedia);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnCallHotline = findViewById(R.id.btnCallHotline);

        // Bottom nav
        findViewById(R.id.navTahanan).setOnClickListener(v -> {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        });
        findViewById(R.id.navSaklolo).setOnClickListener(v ->
                startActivity(new Intent(this, HotlineActivity.class))
        );
        findViewById(R.id.navProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class))
        );
    }

    private void prefillCitizenInfo() {
        String firstName = sessionManager.getFirstName();
        String lastName = sessionManager.getLastName();
        String email = sessionManager.getEmail();

        if (!firstName.isEmpty()) etFirstName.setText(firstName);
        if (!lastName.isEmpty()) etLastName.setText(lastName);
        if (!email.isEmpty()) etEmail.setText(email);
    }

    private void setupSpinner() {
        String[] categories = new String[]{
                "Pumili ng uri ng reklamo...",
                "Ingay at Estorbo (Noise Disturbance)",
                "Away Pamilya o Kapitbahay (Neighborhood Dispute)",
                "Araw-araw na Kalinisan (Sanitation & Garbage)",
                "Sakit sa Hayop / Pagsaway (Pet Nuisance)",
                "Iba pa (Others)"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories
        );
        spComplaintType.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnDatePicker.setOnClickListener(v -> showDatePicker());
        etIncidentDate.setOnClickListener(v -> showDatePicker());

        etDescription.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvCharCounter.setText(s.length() + " / 800");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnUploadMedia.setOnClickListener(v ->
                Toast.makeText(
                        this,
                        "Ang mga larawan o dokumento ay maaaring iprisinta nang personal sa Lupon sa oras ng pagdinig.",
                        Toast.LENGTH_LONG
                ).show()
        );

        btnSubmit.setOnClickListener(v -> validateAndSubmit());

        btnCallHotline.setOnClickListener(v -> {
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(Uri.parse("tel:8700112"));
            startActivity(callIntent);
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, yearSelected, monthSelected, daySelected) -> {
                    String formattedDate = String.format(Locale.getDefault(), "%02d/%02d/%04d",
                            monthSelected + 1, daySelected, yearSelected);
                    etIncidentDate.setText(formattedDate);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void validateAndSubmit() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String incidentDate = etIncidentDate.getText().toString().trim();
        String narrative = etDescription.getText().toString().trim();

        if (firstName.isEmpty()) {
            etFirstName.setError("Required");
            etFirstName.requestFocus();
            return;
        }
        if (lastName.isEmpty()) {
            etLastName.setError("Required");
            etLastName.requestFocus();
            return;
        }
        if (phone.isEmpty()) {
            etPhone.setError("Required");
            etPhone.requestFocus();
            return;
        }
        if (incidentDate.isEmpty()) {
            Toast.makeText(this, "Pumili ng petsa ng pangyayari", Toast.LENGTH_SHORT).show();
            return;
        }
        if (spComplaintType.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Pumili ng uri ng reklamo", Toast.LENGTH_SHORT).show();
            return;
        }
        if (narrative.isEmpty()) {
            etDescription.setError("Maglagay ng salaysay");
            etDescription.requestFocus();
            return;
        }
        if (!cbDataPrivacy.isChecked()) {
            Toast.makeText(this, "Kailangan mong lagyan ng tsek ang Data Privacy certification", Toast.LENGTH_SHORT).show();
            return;
        }

        String token = sessionManager.getToken();
        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(this, "Mag-login muna bago magpasa ng reklamo.", Toast.LENGTH_LONG).show();
            return;
        }

        String complaintType = spComplaintType.getSelectedItem().toString();
        String formattedDescription =
                "Petsa ng Pangyayari: " + incidentDate + "\n" +
                        "Numero ng Telepono: +63" + phone + "\n\n" +
                        narrative;

        setSubmitting(true);

        ApiClient.createComplaint(complaintType, formattedDescription, token, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                if (isFinishing() || isDestroyed()) return;
                setSubmitting(false);

                JSONObject data = body.optJSONObject("data");
                String trackingCode = data != null ? data.optString("uuid", "N/A") : "N/A";

                new AlertDialog.Builder(ComplaintActivity.this)
                        .setTitle("Naipasa ang Reklamo")
                        .setMessage("Matagumpay na naisumite ang iyong reklamo.\n\nTracking Number:\n" + trackingCode)
                        .setCancelable(false)
                        .setPositiveButton("OK", (dialog, which) -> finish())
                        .show();
            }

            @Override
            public void onError(String message, boolean networkError) {
                if (isFinishing() || isDestroyed()) return;
                setSubmitting(false);
                Toast.makeText(ComplaintActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setSubmitting(boolean submitting) {
        btnSubmit.setEnabled(!submitting);
        btnSubmit.setText(submitting ? "Ipinapasa..." : SUBMIT_LABEL);
    }
}