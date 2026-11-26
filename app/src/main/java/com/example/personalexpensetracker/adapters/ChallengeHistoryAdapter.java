package com.example.personalexpensetracker.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.Challenge;
import com.example.personalexpensetracker.utils.ChallengeStats;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChallengeHistoryAdapter
        extends RecyclerView.Adapter<ChallengeHistoryAdapter.HistoryViewHolder> {

    public interface OnChallengeActionListener {
        void onChallengeClick(Challenge challenge);

        void onChallengeCancel(Challenge challenge);
    }

    private final List<Challenge> challenges = new ArrayList<>();
    private final Map<Long, ChallengeStats.ChallengeSummary> summaries = new HashMap<>();
    private OnChallengeActionListener listener;

    public void setChallenges(List<Challenge> newChallenges,
                              Map<Long, ChallengeStats.ChallengeSummary> newSummaries) {
        challenges.clear();
        if (newChallenges != null) {
            challenges.addAll(newChallenges);
        }
        summaries.clear();
        if (newSummaries != null) {
            summaries.putAll(newSummaries);
        }
        notifyDataSetChanged();
    }

    public void setOnChallengeActionListener(OnChallengeActionListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_challenge_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        Challenge challenge = challenges.get(position);
        ChallengeStats.ChallengeSummary summary = summaries.get(challenge.getChallengeId());
        Context context = holder.itemView.getContext();

        holder.name.setText(challenge.getChallengeName());
        holder.dates.setText(context.getString(R.string.challenge_history_dates,
                DateUtils.toDisplayDate(challenge.getStartDate()),
                DateUtils.toDisplayDate(challenge.getEndDate())));

        int percent = summary == null ? 0 : summary.getProgressPercent();
        int completedDays = summary == null ? 0 : summary.noSpendDays;
        int duration = summary == null ? challenge.getDurationDays() : summary.durationDays;
        double saved = summary == null ? 0 : summary.saved;

        holder.progress.setProgressCompat(percent, false);
        holder.progressText.setText(context.getString(R.string.challenge_completed_days,
                completedDays, duration));
        holder.saved.setText(context.getString(R.string.challenge_history_saved,
                CurrencyUtils.formatWhole(saved)));

        holder.status.setText(statusLabel(context, challenge));
        int statusColor;
        if (Challenge.STATUS_CANCELLED.equals(challenge.getStatus())) {
            statusColor = context.getColor(R.color.fin_text_muted);
        } else if (Challenge.STATUS_COMPLETED.equals(challenge.getStatus())) {
            statusColor = context.getColor(R.color.fin_success);
        } else {
            statusColor = context.getColor(R.color.fin_orange_highlight);
        }
        holder.status.setTextColor(statusColor);

        boolean cancellable = Challenge.STATUS_ACTIVE.equals(challenge.getStatus());
        holder.cancel.setVisibility(cancellable ? View.VISIBLE : View.GONE);
        holder.cancel.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChallengeCancel(challenge);
            }
        });
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onChallengeClick(challenge);
            }
        });
    }

    private static String statusLabel(Context context, Challenge challenge) {
        if (Challenge.STATUS_CANCELLED.equals(challenge.getStatus())) {
            return context.getString(R.string.challenge_status_cancelled);
        }
        if (Challenge.STATUS_COMPLETED.equals(challenge.getStatus())) {
            return context.getString(R.string.challenge_status_completed);
        }
        return context.getString(R.string.challenge_status_active);
    }

    @Override
    public int getItemCount() {
        return challenges.size();
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView status;
        final TextView dates;
        final TextView progressText;
        final TextView saved;
        final LinearProgressIndicator progress;
        final MaterialButton cancel;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvHistoryName);
            status = itemView.findViewById(R.id.tvHistoryStatus);
            dates = itemView.findViewById(R.id.tvHistoryDates);
            progressText = itemView.findViewById(R.id.tvHistoryProgress);
            saved = itemView.findViewById(R.id.tvHistorySaved);
            progress = itemView.findViewById(R.id.historyProgress);
            cancel = itemView.findViewById(R.id.btnHistoryCancel);
        }
    }
}
