package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

public class ProfileActivity extends AppCompatActivity {

    private LinearLayout navSaklolo, navTahanan;
    private TextView btnViewID, btnReplaceID, btnOfficeSchedule;
    private TextView tvProfileDocType, tvProfileDocRef, tvProfileDocStatus;
    private TextView tvUploadedFileName, tvUploadedFileDetails;
    private MaterialButton btnUploadID;
    private ActivityResultLauncher<Intent> idPickerLauncher;
    private Uri lastPickedIdUri = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        setupIdPicker();
        initViews();
        setupTopAndBottomBar();
        setupListeners();
    }

    private void setupIdPicker() {
        idPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                        Uri uri = result.getData().getData();
                        lastPickedIdUri = uri;
                        String fileName = getFileNameFromUri(uri);

                        if (tvUploadedFileName != null) {
                            tvUploadedFileName.setText(fileName);
                        }
                        if (tvUploadedFileDetails != null) {
                            tvUploadedFileDetails.setText("Naipasa: Ngayong araw · Handa sa beripikasyon");
                        }
                        Toast.makeText(this, "Matagumpay na napili ang " + fileName + "!", Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private String getFileNameFromUri(Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex >= 0) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception ignored) {}
        }
        if (result == null) {
            result = uri.getPath();
            if (result != null) {
                int cut = result.lastIndexOf('/');
                if (cut != -1) {
                    result = result.substring(cut + 1);
                }
            }
        }
        return result != null ? result : "Naipasa_Valid_ID.jpg";
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadLatestDocumentRequest();
    }

    private void initViews() {
        navSaklolo = findViewById(R.id.navSaklolo);
        navTahanan = findViewById(R.id.navTahanan);

        btnViewID = findViewById(R.id.btnViewID);
        btnReplaceID = findViewById(R.id.btnReplaceID);
        btnUploadID = findViewById(R.id.btnUploadID);
        btnOfficeSchedule = findViewById(R.id.btnOfficeSchedule);
        tvProfileDocType = findViewById(R.id.tvProfileDocType);
        tvProfileDocRef = findViewById(R.id.tvProfileDocRef);
        tvProfileDocStatus = findViewById(R.id.tvProfileDocStatus);
        tvUploadedFileName = findViewById(R.id.tvUploadedFileName);
        tvUploadedFileDetails = findViewById(R.id.tvUploadedFileDetails);

        TextView tvFullName = findViewById(R.id.tvFullName);
        TextView tvResidentId = findViewById(R.id.tvResidentId);
        SessionManager session = new SessionManager(this);
        if (tvFullName != null) {
            String name = session.getFullName();
            if (name != null && !name.trim().isEmpty()) {
                tvFullName.setText(name);
            }
        }
        if (tvResidentId != null) {
            String email = session.getEmail();
            String citizenId = session.getCitizenId();
            if (citizenId != null && !citizenId.trim().isEmpty()) {
                tvResidentId.setText("Citizen ID: " + citizenId);
            } else if (email != null && !email.trim().isEmpty()) {
                tvResidentId.setText(email);
            }
        }

        // Apply verification status dynamically based on session/database isVerified value
        boolean isVerified = session.isVerified();
        View llVerificationBanner = findViewById(R.id.llVerificationBanner);
        TextView tvVerificationText = findViewById(R.id.tvVerificationText);
        TextView tvVerificationStepTag = findViewById(R.id.tvVerificationStepTag);
        TextView tvHeroStatusTag = findViewById(R.id.tvHeroStatusTag);
        TextView tvAccountStatusText = findViewById(R.id.tvAccountStatusText);
        TextView tvIdReviewTag = findViewById(R.id.tvIdReviewTag);

        if (isVerified) {
            if (llVerificationBanner != null) {
                llVerificationBanner.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.nav_green_active));
            }
            if (tvVerificationText != null) {
                tvVerificationText.setText("Beripikado: Nakumpleto na ang beripikasyon ng mamamayan.");
                tvVerificationText.setTextColor(ContextCompat.getColor(this, R.color.white));
            }
            if (tvVerificationStepTag != null) {
                tvVerificationStepTag.setText("Verified");
                tvVerificationStepTag.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.white));
                tvVerificationStepTag.setTextColor(ContextCompat.getColor(this, R.color.nav_green_active));
            }
            if (tvHeroStatusTag != null) {
                tvHeroStatusTag.setText("BERIPIKADONG MAMAMAYAN");
                tvHeroStatusTag.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.nav_green_active));
            }
            if (tvAccountStatusText != null) {
                tvAccountStatusText.setText("Verified Resident");
            }
            if (tvIdReviewTag != null) {
                tvIdReviewTag.setText("● Verified");
                tvIdReviewTag.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.nav_green_active));
                tvIdReviewTag.setTextColor(ContextCompat.getColor(this, R.color.white));
            }
        }
    }

    private void loadLatestDocumentRequest() {
        tvProfileDocType.setText("Loading document status...");
        tvProfileDocRef.setText("");
        tvProfileDocStatus.setText("Loading");

        String token = new SessionManager(this).getToken();
        ApiClient.getAuthenticatedJson("/api/document-requests", token, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                if (isFinishing() || isDestroyed()) return;

                JSONArray requests = body.optJSONArray("data");
                if (requests == null) {
                    showDocumentRequestError("Invalid response");
                    return;
                }

                JSONObject latest = null;
                String latestDate = "";
                for (int i = 0; i < requests.length(); i++) {
                    JSONObject request = requests.optJSONObject(i);
                    if (request == null) continue;
                    String createdAt = request.optString("createdAt", "");
                    if (latest == null || createdAt.compareTo(latestDate) > 0) {
                        latest = request;
                        latestDate = createdAt;
                    }
                }

                if (latest == null) {
                    tvProfileDocType.setText("No document requests yet");
                    tvProfileDocRef.setText("");
                    tvProfileDocStatus.setText("None");
                    return;
                }

                tvProfileDocType.setText(latest.optString("docType", "Document request"));
                String uuid = latest.optString("uuid", "");
                tvProfileDocRef.setText(uuid.isEmpty() ? "" : "Tracking #: " + uuid);
                tvProfileDocStatus.setText(formatDocumentStatus(latest.optString("status", "unknown")));
            }

            @Override
            public void onError(String message, boolean networkError) {
                if (isFinishing() || isDestroyed()) return;
                showDocumentRequestError(message);
            }
        });
    }

    private void showDocumentRequestError(String message) {
        tvProfileDocType.setText("Document status unavailable");
        tvProfileDocRef.setText(message);
        tvProfileDocStatus.setText("Unavailable");
    }

    private String formatDocumentStatus(String status) {
        if ("for validation".equalsIgnoreCase(status)) return "For validation";
        if ("open".equalsIgnoreCase(status)) return "Open";
        if ("processing".equalsIgnoreCase(status)) return "Processing";
        if ("closed".equalsIgnoreCase(status)) return "Closed";
        return status;
    }

    private void setupTopAndBottomBar() {
        // Set Top Bar Screen Title to Citizen Profile
        TextView tvBarangayHome = findViewById(R.id.tvBarangayHome);
        if (tvBarangayHome != null) {
            tvBarangayHome.setText("Citizen Profile");
        }

        // Set Bottom Navigation Active State for Profile Tab
        ImageView ivTahananIcon = findViewById(R.id.ivTahananIcon);
        TextView tvTahananText = findViewById(R.id.tvTahananText);
        ImageView ivProfileIcon = findViewById(R.id.ivProfileIcon);
        TextView tvProfileText = findViewById(R.id.tvProfileText);

        int activeColor = ContextCompat.getColor(this, R.color.nav_green_active);
        int inactiveColor = ContextCompat.getColor(this, R.color.nav_green_inactive);

        if (ivTahananIcon != null && tvTahananText != null) {
            ivTahananIcon.setColorFilter(inactiveColor);
            tvTahananText.setTextColor(inactiveColor);
        }

        if (ivProfileIcon != null && tvProfileText != null) {
            ivProfileIcon.setColorFilter(activeColor);
            tvProfileText.setTextColor(activeColor);
        }
    }

    private void setupListeners() {
        // Bottom Navigation: Saklolo (Hotlines)
        if (navSaklolo != null) {
            navSaklolo.setOnClickListener(v -> 
                startActivity(new Intent(ProfileActivity.this, HotlineActivity.class))
            );
        }

        // Bottom Navigation: Tahanan (Home)
        if (navTahanan != null) {
            navTahanan.setOnClickListener(v -> 
                startActivity(new Intent(ProfileActivity.this, HomeActivity.class))
            );
        }

        // Action: View Uploaded ID
        if (btnViewID != null) {
            btnViewID.setOnClickListener(v -> showIdPreviewDialog());
        }

        // Action: Replace Uploaded ID
        if (btnReplaceID != null) {
            btnReplaceID.setOnClickListener(v -> openIdPicker());
        }

        // Action: Upload Valid ID Button
        if (btnUploadID != null) {
            btnUploadID.setOnClickListener(v -> openIdPicker());
        }

        // Action: Office Schedule Information
        if (btnOfficeSchedule != null) {
            btnOfficeSchedule.setOnClickListener(v -> 
                Toast.makeText(this, "Bukas ang Desk 2 Lunes - Biyernes, 8:00 AM - 5:00 PM", Toast.LENGTH_LONG).show()
            );
        }
    }

    private void showIdPreviewDialog() {
        String fileName = (tvUploadedFileName != null) ? tvUploadedFileName.getText().toString() : "PhilID_DelaCruz";

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Naipasa na ID: " + fileName);

        ImageView imageView = new ImageView(this);
        imageView.setPadding(32, 32, 32, 32);
        imageView.setAdjustViewBounds(true);
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);

        if (lastPickedIdUri != null) {
            imageView.setImageURI(lastPickedIdUri);
        } else {
            imageView.setImageResource(R.drawable.ic_resident_id);
        }

        builder.setView(imageView);
        builder.setPositiveButton("Isara", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void openIdPicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        String[] mimeTypes = {"image/jpeg", "image/png", "application/pdf"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        if (idPickerLauncher != null) {
            idPickerLauncher.launch(Intent.createChooser(intent, "Pumili ng Valid ID File"));
        }
    }
}