package com.example.personalexpensetracker.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.AchievementBadge;

import java.util.ArrayList;
import java.util.List;

public class BadgeAdapter extends RecyclerView.Adapter<BadgeAdapter.BadgeViewHolder> {

    private final List<AchievementBadge> badges = new ArrayList<>();

    public void setBadges(List<AchievementBadge> newBadges) {
        badges.clear();
        if (newBadges != null) {
            badges.addAll(newBadges);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BadgeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_badge, parent, false);
        return new BadgeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BadgeViewHolder holder, int position) {
        AchievementBadge badge = badges.get(position);
        Context context = holder.itemView.getContext();

        holder.title.setText(badge.getTitle());
        holder.description.setText(badge.getDescription());
        holder.icon.setImageResource(badge.getIconRes());

        int accent = badge.isUnlocked()
                ? context.getColor(R.color.fin_orange)
                : context.getColor(R.color.fin_text_muted);
        ImageViewCompat.setImageTintList(holder.icon, ColorStateList.valueOf(accent));
        holder.icon.setBackgroundTintList(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(accent, badge.isUnlocked() ? 42 : 22)));

        holder.status.setText(badge.isUnlocked()
                ? R.string.challenge_badge_unlocked : R.string.challenge_badge_locked);
        holder.status.setTextColor(badge.isUnlocked()
                ? context.getColor(R.color.fin_orange_highlight)
                : context.getColor(R.color.fin_text_muted));
        holder.title.setAlpha(badge.isUnlocked() ? 1f : 0.65f);
        holder.description.setAlpha(badge.isUnlocked() ? 1f : 0.55f);
    }

    @Override
    public int getItemCount() {
        return badges.size();
    }

    static class BadgeViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView description;
        final TextView status;

        BadgeViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivBadge);
            title = itemView.findViewById(R.id.tvBadgeTitle);
            description = itemView.findViewById(R.id.tvBadgeDescription);
            status = itemView.findViewById(R.id.tvBadgeStatus);
        }
    }
}
