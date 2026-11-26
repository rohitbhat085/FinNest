package com.example.personalexpensetracker.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.utils.CurrencyUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight interactive bar chart. Draws orange bars on a dark background,
 * muted grid lines and reveals the exact amount when a bar is tapped.
 */
public class BarChartView extends View {

    public static class BarEntry {
        public final String label;
        public final double value;

        public BarEntry(String label, double value) {
            this.label = label;
            this.value = value;
        }
    }

    private final List<BarEntry> entries = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    private int selectedIndex = -1;
    private int barColor;
    private int highlightColor;
    private int emptyBarColor;

    public BarChartView(Context context) {
        this(context, null);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        barColor = ContextCompat.getColor(context, R.color.fin_orange);
        highlightColor = ContextCompat.getColor(context, R.color.fin_orange_highlight);
        emptyBarColor = ContextCompat.getColor(context, R.color.fin_divider);

        gridPaint.setColor(ContextCompat.getColor(context, R.color.fin_divider));
        gridPaint.setStrokeWidth(dp(1));
        textPaint.setColor(ContextCompat.getColor(context, R.color.fin_text_muted));
        textPaint.setTextSize(sp(10));
        valuePaint.setColor(ContextCompat.getColor(context, R.color.fin_text_primary));
        valuePaint.setTextSize(sp(11));
        valuePaint.setFakeBoldText(true);
    }

    public void setEntries(List<BarEntry> newEntries) {
        entries.clear();
        if (newEntries != null) {
            entries.addAll(newEntries);
        }
        selectedIndex = -1;
        invalidate();
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public void clearSelection() {
        selectedIndex = -1;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (entries.isEmpty()) {
            return;
        }

        float left = dp(38);
        float right = getWidth() - dp(8);
        float top = dp(28);
        float bottom = getHeight() - dp(30);
        if (right <= left || bottom <= top) {
            return;
        }

        double maxValue = 0;
        for (BarEntry entry : entries) {
            maxValue = Math.max(maxValue, entry.value);
        }
        double axisMax = niceMaximum(maxValue);

        drawGrid(canvas, left, right, top, bottom, axisMax);
        drawBars(canvas, left, right, top, bottom, axisMax);
    }

    private void drawGrid(Canvas canvas, float left, float right, float top, float bottom,
                          double axisMax) {
        for (int i = 0; i <= 3; i++) {
            float y = bottom - (bottom - top) * (i / 3f);
            canvas.drawLine(left, y, right, y, gridPaint);
            double value = axisMax * (i / 3d);
            String label = CurrencyUtils.formatShort(value);
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(label, left - dp(6), y + dp(3), textPaint);
        }
    }

    private void drawBars(Canvas canvas, float left, float right, float top, float bottom,
                          double axisMax) {
        int count = entries.size();
        float slot = (right - left) / count;
        float barWidth = Math.min(dp(28), slot * 0.58f);
        int labelStep = count <= 8 ? 1 : (count <= 15 ? 2 : 5);

        for (int i = 0; i < count; i++) {
            BarEntry entry = entries.get(i);
            float centerX = left + slot * i + slot / 2f;
            float height = (float) ((bottom - top) * (entry.value / axisMax));
            if (height < dp(3)) {
                height = dp(3);
            }
            barRect.set(centerX - barWidth / 2f, bottom - height,
                    centerX + barWidth / 2f, bottom);

            boolean selected = i == selectedIndex;
            barPaint.setColor(entry.value <= 0 ? emptyBarColor
                    : (selected ? highlightColor : barColor));
            canvas.drawRoundRect(barRect, dp(6), dp(6), barPaint);

            if (selected && entry.value > 0) {
                valuePaint.setTextAlign(Paint.Align.CENTER);
                float textY = Math.max(top, barRect.top - dp(7));
                canvas.drawText(CurrencyUtils.formatWhole(entry.value), centerX, textY, valuePaint);
            }

            boolean drawLabel = i % labelStep == 0 || i == count - 1;
            if (drawLabel) {
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(entry.label, centerX, bottom + dp(17), textPaint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (entries.isEmpty()) {
            return super.onTouchEvent(event);
        }
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float left = dp(38);
            float right = getWidth() - dp(8);
            if (event.getX() >= left && event.getX() <= right) {
                float slot = (right - left) / entries.size();
                int index = (int) ((event.getX() - left) / slot);
                index = Math.max(0, Math.min(entries.size() - 1, index));
                selectedIndex = index == selectedIndex ? -1 : index;
                invalidate();
                if (selectedIndex >= 0) {
                    announceForAccessibility(CurrencyUtils.formatWhole(
                            entries.get(selectedIndex).value));
                }
                performClick();
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private double niceMaximum(double value) {
        if (value <= 0) {
            return 100;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(value)));
        double normalized = value / magnitude;
        double nice;
        if (normalized <= 1) {
            nice = 1;
        } else if (normalized <= 2) {
            nice = 2;
        } else if (normalized <= 5) {
            nice = 5;
        } else {
            nice = 10;
        }
        return nice * magnitude;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
