package com.example.personalexpensetracker.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.ChallengeDay;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ChallengeCalendarAdapter
        extends RecyclerView.Adapter<ChallengeCalendarAdapter.DayViewHolder> {

    public interface OnDayClickListener {
        void onDayClick(ChallengeDay day);
    }

    private final List<ChallengeDay> days = new ArrayList<>();
    private OnDayClickListener listener;

    public void setDays(List<ChallengeDay> newDays) {
        days.clear();
        if (newDays != null) {
            days.addAll(newDays);
        }
        notifyDataSetChanged();
    }

    public void setOnDayClickListener(OnDayClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_challenge_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        ChallengeDay day = days.get(position);
        Context context = holder.itemView.getContext();

        holder.number.setText(dayNumber(day.getDate()));
        holder.weekday.setText(weekday(day.getDate()));

        int color;
        int background;
        int stroke;
        int textColor;
        if (ChallengeDay.STATUS_COMPLETED.equals(day.getStatus())) {
            color = context.getColor(R.color.fin_success);
            background = ColorUtils.setAlphaComponent(color, 30);
            stroke = ColorUtils.setAlphaComponent(color, 90);
            textColor = context.getColor(R.color.fin_success);
        } else if (ChallengeDay.STATUS_SPENDING.equals(day.getStatus())
                || ChallengeDay.STATUS_MISSED.equals(day.getStatus())) {
            color = context.getColor(R.color.fin_error);
            background = ColorUtils.setAlphaComponent(color, 26);
            stroke = ColorUtils.setAlphaComponent(color, 80);
            textColor = context.getColor(R.color.fin_error);
        } else if (ChallengeDay.STATUS_TODAY.equals(day.getStatus())) {
            color = context.getColor(R.color.fin_orange);
            background = ColorUtils.setAlphaComponent(color, 30);
            stroke = color;
            textColor = context.getColor(R.color.fin_orange_highlight);
        } else {
            color = context.getColor(R.color.fin_text_muted);
            background = context.getColor(R.color.fin_bg_secondary);
            stroke = context.getColor(R.color.fin_divider);
            textColor = context.getColor(R.color.fin_text_secondary);
        }

        holder.card.setCardBackgroundColor(background);
        holder.card.setStrokeColor(ColorStateList.valueOf(stroke));
        holder.number.setTextColor(textColor);
        holder.viewDot.setBackgroundTintList(ColorStateList.valueOf(color));

        holder.itemView.setContentDescription(context.getString(
                R.string.challenge_day_content_description,
                DateUtils.toDisplayDate(day.getDate()), statusLabel(context, day)));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDayClick(day);
            }
        });
    }

    private static String dayNumber(String date) {
        if (date == null || date.length() < 10) {
            return "";
        }
        try {
            return String.valueOf(Integer.parseInt(date.substring(8, 10)));
        } catch (NumberFormatException e) {
            return date.substring(8, 10);
        }
    }

    private static String weekday(String date) {
        Calendar calendar = DateUtils.toCalendar(date);
        return new SimpleDateFormat("EEE", Locale.ENGLISH).format(calendar.getTime());
    }

    private static String statusLabel(Context context, ChallengeDay day) {
        if (ChallengeDay.STATUS_COMPLETED.equals(day.getStatus())) {
            return context.getString(R.string.challenge_day_completed);
        }
        if (ChallengeDay.STATUS_SPENDING.equals(day.getStatus())) {
            return context.getString(R.string.challenge_spent_format,
                    CurrencyUtils.formatWhole(day.getSpent()));
        }
        if (ChallengeDay.STATUS_MISSED.equals(day.getStatus())) {
            return context.getString(R.string.challenge_day_missed);
        }
        if (ChallengeDay.STATUS_TODAY.equals(day.getStatus())) {
            return context.getString(R.string.challenge_day_today);
        }
        return context.getString(R.string.challenge_day_upcoming);
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final TextView number;
        final TextView weekday;
        final View viewDot;

        DayViewHolder(@NonNull View itemView) {
            super(itemView);
            card = (MaterialCardView) itemView;
            number = itemView.findViewById(R.id.tvDayNumber);
            weekday = itemView.findViewById(R.id.tvDayWeekday);
            viewDot = itemView.findViewById(R.id.viewDayDot);
        }
    }
}
