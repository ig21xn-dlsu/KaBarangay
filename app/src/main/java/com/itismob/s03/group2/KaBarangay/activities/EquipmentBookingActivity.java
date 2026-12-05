package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.adapters.EquipmentAdapter;
import com.itismob.s03.group2.KaBarangay.models.EquipmentItem;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class EquipmentBookingActivity extends AppCompatActivity {
    private final List<EquipmentItem> allItems = Arrays.asList(
            new EquipmentItem("KAGANAPAN • EVENTS", "Mga Tolda • Canopy Tents", "10x10ft & 10x20ft heavy-duty pop-up and steel pole tarpaulin shelters", "Availability to be confirmed", R.drawable.ic_logo_placeholder),
            new EquipmentItem("KAGANAPAN • SEATING", "Mga Upuan • Monoblock Chairs", "Heavy-duty plastic chairs for assemblies, wakes, and family gatherings", "Availability to be confirmed", R.drawable.ic_logo_placeholder),
            new EquipmentItem("KAGANAPAN • TABLES", "Mga Mesa • Folding & Long Tables", "6ft & 8ft foldable catering tables, registration desks, and buffet surfaces", "Availability to be confirmed", R.drawable.ic_logo_placeholder),
            new EquipmentItem("PALAKASAN • SPORTS", "Mga Bola • Basketball & Volleyball", "Official regulation size 7 basketballs, competition volleyballs, and court nets", "Availability to be confirmed", R.drawable.ic_logo_placeholder),
            new EquipmentItem("IBA PA • MISCELLANEOUS", "Iba Pang Kagamitan • Public Gear", "Portable PA sound systems, wireless mics, wooden podium, emergency cots", "Availability to be confirmed", R.drawable.ic_logo_placeholder)
    );
    private EquipmentAdapter adapter;
    private String selectedCategory = "Lahat (All)";
    private LinearLayout equipmentRequests;
    private TextView equipmentRequestsMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_equipment_booking);
        equipmentRequests = findViewById(R.id.llEquipmentRequests);
        equipmentRequestsMessage = findViewById(R.id.tvEquipmentRequestsMessage);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        RecyclerView recyclerView = findViewById(R.id.rvEquipment);
        adapter = new EquipmentAdapter(allItems, item -> {
            Intent intent = new Intent(this, BookingRequestActivity.class);
            intent.putExtra(BookingRequestActivity.EXTRA_EQUIPMENT_TITLE, item.getTitle());
            startActivity(intent);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        EditText search = findViewById(R.id.etEquipmentSearch);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filterItems(s.toString()); }
            @Override public void afterTextChanged(Editable s) { }
        });

        setupCategory(findViewById(R.id.chipAll), "Lahat (All)");
        setupCategory(findViewById(R.id.chipEvents), "Kaganapan (Events)");
        setupCategory(findViewById(R.id.chipSports), "Palakasan (Sports)");
        findViewById(R.id.btnBackToServices).setOnClickListener(v -> finish());

        // Bottom nav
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

    @Override
    protected void onResume() {
        super.onResume();
        loadEquipmentRequests();
    }

    private void loadEquipmentRequests() {
        equipmentRequests.removeAllViews();
        equipmentRequestsMessage.setText("Loading your equipment requests...");

        String token = new SessionManager(this).getToken();
        ApiClient.getAuthenticatedJson("/api/equipment-requests", token, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                if (isFinishing() || isDestroyed()) return;

                JSONArray requests = body.optJSONArray("data");
                if (requests == null) {
                    showEquipmentRequestError("The server returned an invalid request list.");
                    return;
                }

                for (int i = 0; i < requests.length(); i++) {
                    JSONObject request = requests.optJSONObject(i);
                    if (request != null) equipmentRequests.addView(createEquipmentRequestCard(request));
                }

                if (equipmentRequests.getChildCount() == 0) {
                    equipmentRequestsMessage.setText("You have not submitted any equipment requests yet.");
                } else {
                    equipmentRequestsMessage.setText("");
                }
            }

            @Override
            public void onError(String message, boolean networkError) {
                if (isFinishing() || isDestroyed()) return;
                showEquipmentRequestError(message);
            }
        });
    }

    private LinearLayout createEquipmentRequestCard(JSONObject request) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(14);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundResource(R.drawable.bg_rounded_card_beige);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);

        TextView title = new TextView(this);
        title.setText(request.optString("nameOfEquipment", "Equipment request"));
        title.setTextColor(getColor(R.color.nav_green_active));
        title.setTextSize(16);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(title);

        addEquipmentRequestDetail(card, "Tracking number", request.optString("uuid", ""));
        addEquipmentRequestDetail(card, "Status", formatStatus(request.optString("status", "unknown")));
        addEquipmentRequestDetail(card, "Rejection reason", request.optString("rejectionReason", ""));

        int quantity = request.optInt("quantity", 0);
        if (quantity > 0) {
            addEquipmentRequestDetail(card, "Quantity", String.valueOf(quantity));
        }
        addEquipmentRequestDetail(card, "Purpose", request.optString("purpose", ""));
        addEquipmentRequestDetail(card, "Booking date", request.optString("bookingDate", ""));
        addEquipmentRequestDetail(card, "Booking time", request.optString("bookingTime", ""));
        addEquipmentRequestDetail(card, "Contact number", request.optString("contactNumber", ""));
        return card;
    }

    private void addEquipmentRequestDetail(LinearLayout card, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        TextView detail = new TextView(this);
        detail.setText(label + ": " + value);
        detail.setTextColor(getColor(R.color.text_gray_green));
        detail.setTextSize(13);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(5);
        card.addView(detail, params);
    }

    private String formatStatus(String status) {
        if (status.isEmpty()) return "Unknown";
        return status.substring(0, 1).toUpperCase(Locale.ROOT) + status.substring(1);
    }

    private void showEquipmentRequestError(String message) {
        equipmentRequests.removeAllViews();
        equipmentRequestsMessage.setText("Could not load requests: " + message);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupCategory(TextView chip, String category) {
        chip.setOnClickListener(v -> {
            selectedCategory = category;
            filterItems(((EditText) findViewById(R.id.etEquipmentSearch)).getText().toString());
        });
    }

    private void filterItems(String query) {
        String normalizedQuery = query.toLowerCase(Locale.ROOT).trim();
        List<EquipmentItem> filtered = new ArrayList<>();
        for (EquipmentItem item : allItems) {
            boolean matchesCategory = selectedCategory.startsWith("Lahat")
                    || item.getCategory().toLowerCase(Locale.ROOT).contains(selectedCategory.substring(0, 8).toLowerCase(Locale.ROOT));
            boolean matchesSearch = normalizedQuery.isEmpty()
                    || item.getTitle().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                    || item.getDescription().toLowerCase(Locale.ROOT).contains(normalizedQuery);
            if (matchesCategory && matchesSearch) filtered.add(item);
        }
        adapter.updateItems(filtered);
    }
}