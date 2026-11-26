package com.example.personalexpensetracker.utils;

import com.example.personalexpensetracker.models.Challenge;
import com.example.personalexpensetracker.models.ChallengeDay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure calculation layer for the No-Spend Challenge. All values come from the
 * saved challenges and the existing expenses table.
 */
public final class ChallengeStats {

    public static final class ChallengeSummary {
        public final Challenge challenge;
        public final List<ChallengeDay> days = new ArrayList<>();
        public final double saved;
        public final int noSpendDays;
        public final int endedDays;
        public final int remainingDays;
        public final int durationDays;

        ChallengeSummary(Challenge challenge, double saved, int noSpendDays, int endedDays,
                         int remainingDays, int durationDays) {
            this.challenge = challenge;
            this.saved = saved;
            this.noSpendDays = noSpendDays;
            this.endedDays = endedDays;
            this.remainingDays = remainingDays;
            this.durationDays = durationDays;
        }

        public int getProgressPercent() {
            if (durationDays <= 0) {
                return 0;
            }
            return Math.min(100, (int) Math.round((noSpendDays * 100d) / durationDays));
        }
    }

    private final String today;
    private final Map<Long, ChallengeSummary> summaries = new LinkedHashMap<>();
    private final Set<String> challengeDates = new HashSet<>();
    private final Set<String> noSpendDates = new HashSet<>();
    private int currentStreak;
    private int longestStreak;
    private int completedChallenges;
    private double totalSaved;

    private ChallengeStats(String today) {
        this.today = today;
    }

    public static ChallengeStats compute(List<Challenge> challenges,
                                         Map<String, Double> dailySpend) {
        String today = DateUtils.today();
        ChallengeStats stats = new ChallengeStats(today);
        if (challenges == null) {
            return stats;
        }

        for (Challenge challenge : challenges) {
            boolean cancelled = challenge.isCancelled();
            List<ChallengeDay> days = new ArrayList<>();
            int noSpendDays = 0;
            int endedDays = 0;
            int remainingDays = 0;
            double saved = 0;
            String cursor = challenge.getStartDate();

            int guard = 0;
            while (cursor != null && cursor.compareTo(challenge.getEndDate()) <= 0
                    && guard < 3700) {
                double spent = value(dailySpend, cursor);
                boolean ended = cursor.compareTo(today) < 0;
                boolean isToday = cursor.equals(today);
                String status;
                if (isToday) {
                    status = spent > 0
                            ? ChallengeDay.STATUS_SPENDING : ChallengeDay.STATUS_TODAY;
                } else if (!ended) {
                    status = ChallengeDay.STATUS_UPCOMING;
                } else if (spent > 0) {
                    status = ChallengeDay.STATUS_MISSED;
                } else {
                    status = ChallengeDay.STATUS_COMPLETED;
                }

                double daySaved = 0;
                if (ended) {
                    endedDays++;
                    daySaved = spent <= 0
                            ? challenge.getDailyAllowance()
                            : Math.max(0, challenge.getDailyAllowance() - spent);
                    if (!cancelled) {
                        stats.challengeDates.add(cursor);
                        if (spent <= 0) {
                            stats.noSpendDates.add(cursor);
                            noSpendDays++;
                        }
                        saved += daySaved;
                    }
                } else if (cursor.compareTo(today) > 0) {
                    remainingDays++;
                }

                days.add(new ChallengeDay(cursor, spent, challenge.getDailyAllowance(),
                        daySaved, status, ended));
                cursor = DateUtils.addDays(cursor, 1);
                guard++;
            }

            ChallengeSummary summary = new ChallengeSummary(challenge, saved, noSpendDays,
                    endedDays, remainingDays, days.size());
            summary.days.addAll(days);
            stats.summaries.put(challenge.getChallengeId(), summary);

            if (!cancelled) {
                stats.totalSaved += saved;
                boolean completed = Challenge.STATUS_COMPLETED.equals(challenge.getStatus())
                        || challenge.getEndDate().compareTo(today) < 0;
                if (completed) {
                    stats.completedChallenges++;
                }
            }
        }

        stats.currentStreak = stats.calculateCurrentStreak(dailySpend);
        stats.longestStreak = stats.calculateLongestStreak(dailySpend);
        return stats;
    }

    private static double value(Map<String, Double> map, String date) {
        if (map == null) {
            return 0;
        }
        Double value = map.get(date);
        return value == null ? 0 : value;
    }

    private int calculateCurrentStreak(Map<String, Double> dailySpend) {
        String cursor = DateUtils.yesterday();
        int streak = 0;
        int guard = 0;
        while (challengeDates.contains(cursor) && value(dailySpend, cursor) <= 0
                && guard < 3700) {
            streak++;
            cursor = DateUtils.addDays(cursor, -1);
            guard++;
        }
        return streak;
    }

    private int calculateLongestStreak(Map<String, Double> dailySpend) {
        List<String> sorted = new ArrayList<>(challengeDates);
        Collections.sort(sorted);
        int longest = 0;
        int run = 0;
        String previous = null;
        boolean previousWasNoSpend = false;
        for (String date : sorted) {
            boolean noSpend = value(dailySpend, date) <= 0;
            if (noSpend) {
                boolean consecutive = previous != null && previousWasNoSpend
                        && DateUtils.addDays(previous, 1).equals(date);
                run = consecutive ? run + 1 : 1;
                longest = Math.max(longest, run);
            } else {
                run = 0;
            }
            previous = date;
            previousWasNoSpend = noSpend;
        }
        return longest;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public int getLongestStreak() {
        return longestStreak;
    }

    public int getTotalNoSpendDays() {
        return noSpendDates.size();
    }

    public int getCompletedChallenges() {
        return completedChallenges;
    }

    public double getTotalSaved() {
        return totalSaved;
    }

    public Set<String> getChallengeDates() {
        return challengeDates;
    }

    public String getToday() {
        return today;
    }

    public ChallengeSummary getSummary(long challengeId) {
        return summaries.get(challengeId);
    }

    public Map<Long, ChallengeSummary> getSummaries() {
        return new HashMap<>(summaries);
    }
}
