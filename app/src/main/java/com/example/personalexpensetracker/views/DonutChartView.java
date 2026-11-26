package com.example.personalexpensetracker.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.models.CategorySlice;

import java.util.ArrayList;
import java.util.List;

/**
 * Donut chart for category spending. The total is drawn in the centre.
 */
public class DonutChartView extends View {

    private final List<CategorySlice> slices = new ArrayList<>();
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private String centerValue = "";
    private String centerLabel = "";

    public DonutChartView(Context context) {
        this(context, null);
    }

    public DonutChartView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public DonutChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(dp(26));
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(dp(26));
        trackPaint.setColor(ContextCompat.getColor(context, R.color.fin_bg_secondary));

        valuePaint.setColor(ContextCompat.getColor(context, R.color.fin_text_primary));
        valuePaint.setTextSize(sp(21));
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextAlign(Paint.Align.CENTER);

        labelPaint.setColor(ContextCompat.getColor(context, R.color.fin_text_muted));
        labelPaint.setTextSize(sp(10));
        labelPaint.setLetterSpacing(0.08f);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<CategorySlice> newSlices, String label, String value) {
        slices.clear();
        if (newSlices != null) {
            slices.addAll(newSlices);
        }
        centerLabel = label == null ? "" : label;
        centerValue = value == null ? "" : value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float size = Math.min(getWidth(), getHeight());
        float stroke = dp(26);
        float radius = size / 2f - stroke / 2f - dp(6);
        if (radius <= 0) {
            return;
        }
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        double total = 0;
        for (CategorySlice slice : slices) {
            if (slice.getAmount() > 0) {
                total += slice.getAmount();
            }
        }

        canvas.drawArc(arcRect, 0, 360, false, trackPaint);
        if (total > 0) {
            float start = -90f;
            float gap = slices.size() > 1 ? 2.5f : 0f;
            for (CategorySlice slice : slices) {
                if (slice.getAmount() <= 0) {
                    continue;
                }
                float sweep = (float) (360d * (slice.getAmount() / total));
                arcPaint.setColor(slice.getColor());
                canvas.drawArc(arcRect, start + gap / 2f, Math.max(0, sweep - gap),
                        false, arcPaint);
                start += sweep;
            }
        }

        if (!centerValue.isEmpty()) {
            canvas.drawText(centerValue, cx, cy + dp(2), valuePaint);
        }
        if (!centerLabel.isEmpty()) {
            canvas.drawText(centerLabel, cx, cy + dp(18), labelPaint);
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
