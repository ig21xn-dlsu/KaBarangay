package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.session.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

public class DocumentRequestActivity extends AppCompatActivity {

    private LinearLayout documentRequests;
    private TextView requestsMessage;
    private TextView activeCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_request);

        documentRequests = findViewById(R.id.llDocumentRequests);
        documentRequests.removeAllViews();
        requestsMessage = findViewById(R.id.tvDocumentRequestsMessage);
        activeCount = findViewById(R.id.tvActiveCount);

        // Back
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Call the Civil Desk (opens the dialer, no permission needed)
        findViewById(R.id.btnCallCivilDesk).setOnClickListener(v -> {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:87001234"));
            startActivity(dial);
        });

        // Document request rows
        setupRequestItem(R.id.itemBarangayClearance, "Barangay Clearance");
        setupRequestItem(R.id.itemCertResidency, "Certificate of Residency");
        setupRequestItem(R.id.itemBusinessClearance, "Barangay Business Clearance");
        setupRequestItem(R.id.itemGoodMoral, "Certificate of Good Moral Character");
        setupRequestItem(R.id.itemIndigency, "Certificate of Indigency");
        setupRequestItem(R.id.itemNoObjection, "Certificate of No Objection");

        // Bottom nav (IDs come from layout_bottom_navigation.xml)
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
        loadDocumentRequests();
    }

    private void loadDocumentRequests() {
        documentRequests.removeAllViews();
        documentRequests.setVisibility(View.GONE);
        requestsMessage.setVisibility(View.VISIBLE);
        requestsMessage.setText("Loading your document requests...");
        activeCount.setText("…\nAktibo");

        String token = new SessionManager(this).getToken();
        ApiClient.getAuthenticatedJson("/api/document-requests", token, new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                if (isFinishing() || isDestroyed()) return;

                JSONArray requests = body.optJSONArray("data");
                if (requests == null) {
                    showRequestError("The server returned an invalid request list.");
                    return;
                }

                int activeRequests = 0;
                for (int i = 0; i < requests.length(); i++) {
                    JSONObject request = requests.optJSONObject(i);
                    if (request == null) continue;

                    String status = request.optString("status", "unknown");
                    if (!"closed".equalsIgnoreCase(status)) activeRequests++;
                    documentRequests.addView(createDocumentRequestCard(request, status));
                }

                activeCount.setText(activeRequests + "\nAktibo");
                if (documentRequests.getChildCount() == 0) {
                    requestsMessage.setText("You have not submitted any document requests yet.");
                    requestsMessage.setVisibility(View.VISIBLE);
                } else {
                    requestsMessage.setVisibility(View.GONE);
                    documentRequests.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message, boolean networkError) {
                if (isFinishing() || isDestroyed()) return;
                showRequestError(message);
            }
        });
    }

    private LinearLayout createDocumentRequestCard(JSONObject request, String status) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(14);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundResource(R.drawable.bg_doc_card);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(10);
        card.setLayoutParams(cardParams);

        String docType = request.optString("docType", "Document request");
        TextView title = new TextView(this);
        title.setText(docType);
        title.setTextColor(getColor(R.color.nav_green_active));
        title.setTextSize(16);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(title);

        addRequestDetail(card, "Tracking number", request.optString("uuid", ""));
        addRequestDetail(card, "Status", formatStatus(status));
        addRequestDetail(card, "Rejection reason", request.optString("rejectionReason", ""));
        addRequestDetail(card, "Receipt number", request.optString("receiptNumber", ""));
        addRequestDetail(card, "Submitted", request.optString("createdAt", ""));
        return card;
    }

    private void addRequestDetail(LinearLayout card, String label, String value) {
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
        if ("for validation".equalsIgnoreCase(status)) return "For validation";
        if ("open".equalsIgnoreCase(status)) return "Open";
        if ("processing".equalsIgnoreCase(status)) return "Processing";
        if ("closed".equalsIgnoreCase(status)) return "Closed";
        return status;
    }

    private void showRequestError(String message) {
        documentRequests.removeAllViews();
        documentRequests.setVisibility(View.GONE);
        requestsMessage.setText("Could not load requests: " + message);
        requestsMessage.setVisibility(View.VISIBLE);
        activeCount.setText("-\nAktibo");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupRequestItem(int viewId, String documentName) {
        findViewById(viewId).setOnClickListener(v -> {
            Intent i = new Intent(this, DocumentReceiptActivity.class);
            i.putExtra(DocumentReceiptActivity.EXTRA_DOCUMENT_TYPE, documentName);
            startActivity(i);
        });
    }
}