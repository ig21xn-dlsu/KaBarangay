package com.itismob.s03.group2.KaBarangay.adapters;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s03.group2.KaBarangay.R;
import com.itismob.s03.group2.KaBarangay.models.Hotline;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HotlineAdapter extends RecyclerView.Adapter<HotlineAdapter.HotlineViewHolder> {

    private static final Pattern FIRST_PHONE_NUMBER = Pattern.compile("\\+?[0-9][0-9 .()\\-]*");
    private final List<Hotline> hotlines;

    public HotlineAdapter(List<Hotline> hotlines) {
        this.hotlines = new java.util.ArrayList<>(hotlines);
    }

    public void updateHotlines(List<Hotline> newHotlines) {
        this.hotlines.clear();
        this.hotlines.addAll(newHotlines);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HotlineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hotline, parent, false);
        return new HotlineViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HotlineViewHolder holder, int position) {
        Hotline hotline = hotlines.get(position);

        holder.tvCategory.setText(hotline.getCategory());
        holder.tvTitle.setText(hotline.getTitle());
        holder.tvDescription.setText(hotline.getDescription());
        holder.tvBadge.setText(hotline.getBadgeText());
        holder.tvNumberLabel.setText(hotline.getNumberLabel());
        holder.tvNumber.setText(hotline.getNumber());
        holder.ivIcon.setImageResource(hotline.getIconResId());

        String dialableNumber = findFirstPhoneNumber(hotline.getNumber());
        holder.tvNumber.setEnabled(dialableNumber != null);
        holder.btnCall.setEnabled(dialableNumber != null);
        holder.tvNumber.setOnClickListener(v -> {
            if (dialableNumber != null) openDialer(v, dialableNumber);
        });
        holder.btnCall.setOnClickListener(v -> {
            if (dialableNumber != null) openDialer(v, dialableNumber);
        });
        holder.tvNumber.setOnLongClickListener(v -> {
            if (dialableNumber == null) return true;
            ClipboardManager clipboard = (ClipboardManager)
                    v.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) {
                Toast.makeText(v.getContext(), "Hindi makopya ang numero.", Toast.LENGTH_SHORT).show();
                return true;
            }
            clipboard.setPrimaryClip(ClipData.newPlainText("Hotline number", dialableNumber));
            Toast.makeText(v.getContext(), "Nakopya ang numero: " + dialableNumber, Toast.LENGTH_SHORT).show();
            return true;
        });
    }

    private static String findFirstPhoneNumber(String text) {
        Matcher matcher = FIRST_PHONE_NUMBER.matcher(text);
        if (!matcher.find()) return null;
        String number = matcher.group().trim().replaceAll("[\\s().-]+$", "");
        return number.matches("\\+?[0-9][0-9 .()\\-]*") ? number : null;
    }

    private static void openDialer(View view, String number) {
        Intent dial = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null));
        view.getContext().startActivity(dial);
    }

    @Override
    public int getItemCount() {
        return hotlines.size();
    }

    public static class HotlineViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvTitle, tvDescription, tvBadge, tvNumberLabel, tvNumber;
        View btnCall;
        ImageView ivIcon;

        public HotlineViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvBadge = itemView.findViewById(R.id.tvBadge);
            tvNumberLabel = itemView.findViewById(R.id.tvNumberLabel);
            tvNumber = itemView.findViewById(R.id.tvNumber);
            btnCall = itemView.findViewById(R.id.btnCall);
            ivIcon = itemView.findViewById(R.id.ivIcon);
        }
    }
}