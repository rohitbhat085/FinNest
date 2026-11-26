package com.example.personalexpensetracker.models;

public class CategorySlice {

    private final String category;
    private final double amount;
    private final int percent;
    private final int color;

    public CategorySlice(String category, double amount, int percent, int color) {
        this.category = category;
        this.amount = amount;
        this.percent = percent;
        this.color = color;
    }

    public String getCategory() {
        return category;
    }

    public double getAmount() {
        return amount;
    }

    public int getPercent() {
        return percent;
    }

    public int getColor() {
        return color;
    }
}
