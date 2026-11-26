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
import com.example.personalexpensetracker.models.CategorySlice;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class CategoryBreakdownAdapter
        extends RecyclerView.Adapter<CategoryBreakdownAdapter.SliceViewHolder> {

    private final List<CategorySlice> slices = new ArrayList<>();

    public void setSlices(List<CategorySlice> newSlices) {
        slices.clear();
        if (newSlices != null) {
            slices.addAll(newSlices);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SliceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_breakdown, parent, false);
        return new SliceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SliceViewHolder holder, int position) {
        CategorySlice slice = slices.get(position);
        Context context = holder.itemView.getContext();
        holder.name.setText(slice.getCategory());
        holder.amount.setText(CurrencyUtils.formatWhole(slice.getAmount()));
        holder.share.setText(context.getString(R.string.analytics_percent_of_total,
                slice.getPercent()));

        holder.icon.setImageResource(CategoryUtils.iconRes(slice.getCategory()));
        ImageViewCompat.setImageTintList(holder.icon, ColorStateList.valueOf(slice.getColor()));
        holder.icon.setBackgroundTintList(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(slice.getColor(), 46)));

        holder.progress.setIndicatorColor(slice.getColor());
        holder.progress.setProgressCompat(slice.getPercent(), false);
    }

    @Override
    public int getItemCount() {
        return slices.size();
    }

    static class SliceViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView share;
        final TextView amount;
        final LinearProgressIndicator progress;

        SliceViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivCategoryIcon);
            name = itemView.findViewById(R.id.tvCategoryName);
            share = itemView.findViewById(R.id.tvCategoryShare);
            amount = itemView.findViewById(R.id.tvCategoryAmount);
            progress = itemView.findViewById(R.id.categoryProgress);
        }
    }
}
