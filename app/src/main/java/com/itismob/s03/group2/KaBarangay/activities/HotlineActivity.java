package com.itismob.s03.group2.KaBarangay.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.adapters.HotlineAdapter;
import com.itismob.s03.group2.KaBarangay.models.Hotline;
import com.itismob.s03.group2.KaBarangay.network.ApiClient;
import com.itismob.s03.group2.KaBarangay.utils.HotlineDataGenerator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HotlineActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private HotlineAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hotline);

        recyclerView = findViewById(R.id.rvHotlines);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new HotlineAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);

        loadHotlines();

        // Bottom nav
        findViewById(R.id.navTahanan).setOnClickListener(v -> {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        });
        findViewById(R.id.navSaklolo).setOnClickListener(v -> loadHotlines());
        findViewById(R.id.navProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class))
        );
    }

    private void loadHotlines() {
        ApiClient.getHotlines(new ApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                if (isFinishing() || isDestroyed()) return;

                JSONArray data = body.optJSONArray("data");
                List<Hotline> fetched = new ArrayList<>();

                if (data != null) {
                    for (int i = 0; i < data.length(); i++) {
                        JSONObject item = data.optJSONObject(i);
                        if (item == null) continue;

                        fetched.add(new Hotline(
                                item.optString("category", ""),
                                item.optString("title", ""),
                                item.optString("description", ""),
                                item.optString("badgeText", ""),
                                item.optString("numberLabel", ""),
                                item.optString("number", ""),
                                resolveIcon(item.optString("iconKey", "default"))
                        ));
                    }
                }

                if (fetched.isEmpty()) {
                    adapter.updateHotlines(HotlineDataGenerator.getHotlines());
                } else {
                    adapter.updateHotlines(fetched);
                }
            }

            @Override
            public void onError(String message, boolean networkError) {
                if (isFinishing() || isDestroyed()) return;

                if (adapter.getItemCount() == 0) {
                    adapter.updateHotlines(HotlineDataGenerator.getHotlines());
                }
                Toast.makeText(
                        HotlineActivity.this,
                        "Hindi makakonekta sa server. Ipinapakita ang offline hotlines.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private int resolveIcon(String iconKey) {
        switch (iconKey) {
            case "tanod":
            case "police":
                return android.R.drawable.ic_secure;
            case "medical":
                return android.R.drawable.ic_menu_add;
            case "fire":
                return android.R.drawable.ic_dialog_alert;
            case "disaster":
                return android.R.drawable.ic_menu_help;
            default:
                return android.R.drawable.ic_menu_call;
        }
    }
}