package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Html;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.method.LinkMovementMethod;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import org.json.JSONArray;
import org.json.JSONObject;

public class HomeActivity extends AppCompatActivity {

    private LinearLayout btnDocRequests, btnComplaints, btnEquipment, btnDirectory;
    private LinearLayout navSaklolo, navProfile;
    private MapView mapView;
    private ImageView btnPrevAnnouncement, btnNextAnnouncement;
    private TextView tvCarouselCounter, tvAnnouncementBadge, tvAnnouncementTime, tvAnnouncementTitle, tvAnnouncementBody;
    private TextView btnViewStatus, tvGreeting;
    private TextView tvActiveDocType, tvActiveDocRef, tvActiveDocStatus;

    private int currentAnnouncementIndex = 1;
    private final int totalAnnouncements = 3;

    // Carousel prototype dataset
    private final String[] badges = {"PUBLIC ADVISORY", "COMMUNITY NOTICE", "HEALTH ADVISORY"};
    private final String[] times = {"Bukas, 7:00 AM", "Linggo, 9:00 AM", "Biyernes, 8:00 AM"};
    private final String[] titles = {
            "Scheduled Barangay Clean-up Drive & Fogging",
            "Barangay General Assembly & Town Hall",
            "Free Medical & Dental Mission 2024"
    };
    private final String[] bodies = {
            "Residents of Purok 1 to 4 are advised that community fogging and drainage clearing will be conducted this Saturday from 7:00 AM to 12:00 PM.",
            "All resident heads of families are invited to attend the quarterly barangay town hall assembly at the Covered Court.",
            "Free health checkups, dental extractions, and vitamins distribution for seniors and children at the Bgy Health Center."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        setupMap();

        initViews();
        setupListeners();
    }

    private void setupMap() {
        Configuration.getInstance().setUserAgentValue(getPackageName());
        mapView = findViewById(R.id.mapView);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);

        GeoPoint barangayHall = new GeoPoint(14.613396162387188, 121.06253366910896);
        mapView.getController().setZoom(15.5);
        mapView.getController().setCenter(barangayHall);

        Marker marker = new Marker(mapView);
        marker.setPosition(barangayHall);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle("Barangay Hall");
        mapView.getOverlays().add(marker);
        marker.showInfoWindow();

        TextView attribution = findViewById(R.id.tvMapAttribution);
        attribution.setText(Html.fromHtml(
                "Map data &copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap contributors</a>",
                Html.FROM_HTML_MODE_LEGACY));
        attribution.setMovementMethod(LinkMovementMethod.getInstance());

        mapView.setOnTouchListener((view, event) -> {
            ViewParent parent = view.getParent();
            if (parent != null) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    parent.requestDisallowInterceptTouchEvent(true);
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    parent.requestDisallowInterceptTouchEvent(false);
                }
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        loadLatestDocumentRequest();
    }

    @Override
    protected void onPause() {
        if (mapView != null) mapView.onPause();
        super.onPause();
    }

    private void initViews() {
        btnDocRequests = findViewById(R.id.btnDocRequests);
        btnComplaints = findViewById(R.id.btnComplaints);
        btnEquipment = findViewById(R.id.btnEquipment);
        btnDirectory = findViewById(R.id.btnDirectory);

        navSaklolo = findViewById(R.id.navSaklolo);
        navProfile = findViewById(R.id.navProfile);

        btnPrevAnnouncement = findViewById(R.id.btnPrevAnnouncement);
        btnNextAnnouncement = findViewById(R.id.btnNextAnnouncement);
        tvCarouselCounter = findViewById(R.id.tvCarouselCounter);

        tvAnnouncementBadge = findViewById(R.id.tvAnnouncementBadge);
        tvAnnouncementTime = findViewById(R.id.tvAnnouncementTime);
        tvAnnouncementTitle = findViewById(R.id.tvAnnouncementTitle);
        tvAnnouncementBody = findViewById(R.id.tvAnnouncementBody);

        btnViewStatus = findViewById(R.id.btnViewStatus);
        tvActiveDocType = findViewById(R.id.tvActiveDocType);
        tvActiveDocRef = findViewById(R.id.tvActiveDocRef);
        tvActiveDocStatus = findViewById(R.id.tvActiveDocStatus);

        tvGreeting = findViewById(R.id.tvGreeting);
        SessionManager session = new SessionManager(this);
        if (tvGreeting != null) {
            String name = session.getFullName();
            if (name != null && !name.trim().isEmpty()) {
                tvGreeting.setText("Magandang araw, " + name + "!");
            }
        }
    }

    private void loadLatestDocumentRequest() {
        tvActiveDocType.setText("Loading document status...");
        tvActiveDocRef.setText("");
        tvActiveDocStatus.setText("Loading");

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
                    tvActiveDocType.setText("No document requests yet");
                    tvActiveDocRef.setText("");
                    tvActiveDocStatus.setText("No requests");
                    return;
                }

                tvActiveDocType.setText(latest.optString("docType", "Document request"));
                String uuid = latest.optString("uuid", "");
                tvActiveDocRef.setText(uuid.isEmpty() ? "" : "Tracking #: " + uuid);
                tvActiveDocStatus.setText(formatDocumentStatus(latest.optString("status", "unknown")));
            }

            @Override
            public void onError(String message, boolean networkError) {
                if (isFinishing() || isDestroyed()) return;
                showDocumentRequestError(message);
            }
        });
    }

    private void showDocumentRequestError(String message) {
        tvActiveDocType.setText("Document status unavailable");
        tvActiveDocRef.setText(message);
        tvActiveDocStatus.setText("Unavailable");
    }

    private String formatDocumentStatus(String status) {
        if ("for validation".equalsIgnoreCase(status)) return "For validation";
        if ("open".equalsIgnoreCase(status)) return "Open";
        if ("processing".equalsIgnoreCase(status)) return "Processing";
        if ("closed".equalsIgnoreCase(status)) return "Closed";
        return status;
    }

    private void setupListeners() {
        // Service Card 1: Document Requests
        if (btnDocRequests != null) {
            btnDocRequests.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, DocumentRequestActivity.class))
            );
        }

        // Service Card 2: Complaints & Blotter
        if (btnComplaints != null) {
            btnComplaints.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, ComplaintActivity.class))
            );
        }

        // Service Card 3: Equipment Booking
        if (btnEquipment != null) {
            btnEquipment.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, EquipmentBookingActivity.class))
            );
        }

        // Service Card 4: Barangay Directory
        if (btnDirectory != null) {
            btnDirectory.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, DirectoryActivity.class))
            );
        }

        // View Active Status Link
        if (btnViewStatus != null) {
            btnViewStatus.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, DocumentRequestActivity.class))
            );
        }

        // Bottom Navigation: Saklolo (Hotlines)
        if (navSaklolo != null) {
            navSaklolo.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, HotlineActivity.class))
            );
        }

        // Bottom Navigation: Profile
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> 
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class))
            );
        }

        // Announcement Carousel Controls
        if (btnPrevAnnouncement != null) {
            btnPrevAnnouncement.setOnClickListener(v -> {
                if (currentAnnouncementIndex > 1) {
                    currentAnnouncementIndex--;
                } else {
                    currentAnnouncementIndex = totalAnnouncements;
                }
                updateAnnouncementContent();
            });
        }

        if (btnNextAnnouncement != null) {
            btnNextAnnouncement.setOnClickListener(v -> {
                if (currentAnnouncementIndex < totalAnnouncements) {
                    currentAnnouncementIndex++;
                } else {
                    currentAnnouncementIndex = 1;
                }
                updateAnnouncementContent();
            });
        }
    }

    private void updateAnnouncementContent() {
        int idx = currentAnnouncementIndex - 1;

        if (tvCarouselCounter != null) {
            tvCarouselCounter.setText("Item " + currentAnnouncementIndex + " of " + totalAnnouncements);
        }
        if (tvAnnouncementBadge != null) {
            tvAnnouncementBadge.setText(badges[idx]);
        }
        if (tvAnnouncementTime != null) {
            tvAnnouncementTime.setText(times[idx]);
        }
        if (tvAnnouncementTitle != null) {
            tvAnnouncementTitle.setText(titles[idx]);
        }
        if (tvAnnouncementBody != null) {
            tvAnnouncementBody.setText(bodies[idx]);
        }
    }
}