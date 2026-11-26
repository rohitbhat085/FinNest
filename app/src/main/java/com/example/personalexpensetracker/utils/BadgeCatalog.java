package com.example.personalexpensetracker.utils;

import android.content.Context;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.AchievementBadge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BadgeCatalog {

    public static final class Definition {
        public final String code;
        public final int titleRes;
        public final int descriptionRes;
        public final int iconRes;
        public final int requiredNoSpendDays;
        public final int requiredStreak;

        Definition(String code, int titleRes, int descriptionRes, int iconRes,
                   int requiredNoSpendDays, int requiredStreak) {
            this.code = code;
            this.titleRes = titleRes;
            this.descriptionRes = descriptionRes;
            this.iconRes = iconRes;
            this.requiredNoSpendDays = requiredNoSpendDays;
            this.requiredStreak = requiredStreak;
        }
    }

    public static final List<Definition> DEFINITIONS = new ArrayList<>();

    static {
        DEFINITIONS.add(new Definition("first_step",
                R.string.challenge_badge_first_step,
                R.string.challenge_badge_first_step_desc,
                R.drawable.ic_star, 1, 0));
        DEFINITIONS.add(new Definition("saving_starter",
                R.string.challenge_badge_saving_starter,
                R.string.challenge_badge_saving_starter_desc,
                R.drawable.ic_savings, 3, 0));
        DEFINITIONS.add(new Definition("smart_saver",
                R.string.challenge_badge_smart_saver,
                R.string.challenge_badge_smart_saver_desc,
                R.drawable.ic_check_circle, 7, 0));
        DEFINITIONS.add(new Definition("money_master",
                R.string.challenge_badge_money_master,
                R.string.challenge_badge_money_master_desc,
                R.drawable.ic_trophy, 15, 0));
        DEFINITIONS.add(new Definition("saving_champion",
                R.string.challenge_badge_saving_champion,
                R.string.challenge_badge_saving_champion_desc,
                R.drawable.ic_challenge, 30, 0));
        DEFINITIONS.add(new Definition("streak_hero",
                R.string.challenge_badge_streak_hero,
                R.string.challenge_badge_streak_hero_desc,
                R.drawable.ic_flame, 0, 7));
    }

    private BadgeCatalog() {
    }

    public static List<AchievementBadge> buildBadges(Context context,
                                                     Map<String, String> unlocked) {
        List<AchievementBadge> badges = new ArrayList<>();
        for (Definition definition : DEFINITIONS) {
            boolean isUnlocked = unlocked != null && unlocked.containsKey(definition.code);
            badges.add(new AchievementBadge(
                    definition.code,
                    context.getString(definition.titleRes),
                    context.getString(definition.descriptionRes),
                    definition.iconRes,
                    isUnlocked,
                    isUnlocked ? unlocked.get(definition.code) : null));
        }
        return badges;
    }

    public static List<String> evaluate(int totalNoSpendDays, int longestStreak) {
        List<String> codes = new ArrayList<>();
        for (Definition definition : DEFINITIONS) {
            boolean noSpendReached = definition.requiredNoSpendDays > 0
                    && totalNoSpendDays >= definition.requiredNoSpendDays;
            boolean streakReached = definition.requiredStreak > 0
                    && longestStreak >= definition.requiredStreak;
            if (noSpendReached || streakReached) {
                codes.add(definition.code);
            }
        }
        return codes;
    }
}
