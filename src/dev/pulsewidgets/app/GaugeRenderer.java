package dev.pulsewidgets.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Renders crisp, antialiased Material You battery & device stat gauges onto Bitmaps
 * for use inside RemoteViews widgets and live in-app previews.
 */
public final class GaugeRenderer {

    private GaugeRenderer() {
    }

    /**
     * Circular ring progress gauge with optional percentage text and charging bolt.
     */
    public static Bitmap renderRing(
            int sizePx,
            int percent,
            boolean charging,
            boolean showPercentText,
            int accentColor,
            int trackColor,
            int textColor,
            float strokeRatio) {
        int size = Math.max(48, sizePx);
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        float stroke = size * strokeRatio;
        float pad = stroke / 2f + size * 0.04f;
        RectF arc = new RectF(pad, pad, size - pad, size - pad);

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(stroke);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(trackColor);
        canvas.drawArc(arc, 0f, 360f, false, trackPaint);

        float sweep = Math.max(0f, Math.min(100, percent)) * 3.6f;
        if (sweep > 0.5f) {
            Paint fgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fgPaint.setStyle(Paint.Style.STROKE);
            fgPaint.setStrokeWidth(stroke);
            fgPaint.setStrokeCap(Paint.Cap.ROUND);
            fgPaint.setColor(accentColor);
            canvas.drawArc(arc, -90f, sweep, false, fgPaint);
        }

        if (showPercentText) {
            String label = percent + "%";
            Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(textColor);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextAlign(Paint.Align.CENTER);
            float baseTextSize = charging ? size * 0.23f : size * 0.27f;
            textPaint.setTextSize(baseTextSize);

            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textCenterY = size / 2f - (fm.ascent + fm.descent) / 2f;
            if (charging) {
                float boltSize = size * 0.16f;
                drawBolt(canvas, size / 2f, size * 0.36f, boltSize, accentColor);
                canvas.drawText(label, size / 2f, textCenterY + size * 0.11f, textPaint);
            } else {
                canvas.drawText(label, size / 2f, textCenterY, textPaint);
            }
        } else if (charging) {
            drawBolt(canvas, size / 2f, size / 2f, size * 0.34f, accentColor);
        } else {
            // Subtle centered dot when neither text nor bolt is shown
            Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
            dot.setColor(accentColor);
            canvas.drawCircle(size / 2f, size / 2f, size * 0.10f, dot);
        }

        return bmp;
    }

    /**
     * Horizontal pill bar (rounded capsule) with smooth fill and optional percent/bolt inside or beside.
     */
    public static Bitmap renderHorizontalPill(
            int widthPx,
            int heightPx,
            int percent,
            boolean charging,
            boolean showPercentText,
            int accentColor,
            int trackColor,
            int onAccentColor,
            int onTrackColor) {
        int w = Math.max(80, widthPx);
        int h = Math.max(20, heightPx);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        float clamped = Math.max(0f, Math.min(100, percent)) / 100f;
        float radius = h / 2f;

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(trackColor);
        RectF fullRect = new RectF(0, 0, w, h);
        canvas.drawRoundRect(fullRect, radius, radius, trackPaint);

        // Clip progress fill smoothly to capsule shape
        int saveCount = canvas.save();
        Path clip = new Path();
        clip.addRoundRect(fullRect, radius, radius, Path.Direction.CW);
        canvas.clipPath(clip);

        float fillW = w * clamped;
        if (fillW > 0f) {
            Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fillPaint.setColor(accentColor);
            // Keep rounded leading edge when partially filled
            float minFill = Math.max(fillW, Math.min(w, h * 0.35f));
            RectF fillRect = new RectF(0, 0, minFill, h);
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint);
        }
        canvas.restoreToCount(saveCount);

        if (showPercentText && h >= 28) {
            String label = percent + "%";
            Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextSize(h * 0.50f);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float cy = h / 2f - (fm.ascent + fm.descent) / 2f;

            boolean enoughFill = fillW >= w * 0.44f;
            float textX = h * 0.46f;
            textPaint.setTextAlign(Paint.Align.LEFT);
            if (charging) {
                float boltX = h * 0.46f;
                drawBolt(canvas, boltX, h / 2f, h * 0.46f, enoughFill ? onAccentColor : onTrackColor);
                textX = h * 0.78f;
            }
            // Choose text color based on fill coverage under the text
            float textRight = textX + textPaint.measureText(label);
            int chosenColor = (fillW >= textRight * 0.85f) ? onAccentColor : onTrackColor;
            textPaint.setColor(chosenColor);
            canvas.drawText(label, textX, cy, textPaint);
        } else if (charging && h >= 24) {
            int iconColor = clamped > 0.5f ? onAccentColor : onTrackColor;
            drawBolt(canvas, w / 2f, h / 2f, h * 0.52f, iconColor);
        }

        return bmp;
    }

    /**
     * Vertical pill capsule filling smoothly from bottom to top with optional percentage label & bolt.
     */
    public static Bitmap renderVerticalPill(
            int widthPx,
            int heightPx,
            int percent,
            boolean charging,
            boolean showPercentText,
            int accentColor,
            int trackColor,
            int onAccentColor,
            int onTrackColor) {
        int w = Math.max(36, widthPx);
        int h = Math.max(64, heightPx);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        // Optional subtle battery cap nub at top for extra polish
        float nubH = h * 0.055f;
        float nubW = w * 0.36f;
        float topOffset = nubH + h * 0.025f;
        Paint nubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        nubPaint.setColor(trackColor);
        RectF nubRect = new RectF((w - nubW) / 2f, 0, (w + nubW) / 2f, nubH * 1.4f);
        canvas.drawRoundRect(nubRect, nubH / 2f, nubH / 2f, nubPaint);

        float bodyH = h - topOffset;
        float radius = Math.min(w * 0.44f, bodyH * 0.28f);
        RectF body = new RectF(0, topOffset, w, h);

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(trackColor);
        canvas.drawRoundRect(body, radius, radius, trackPaint);

        float clamped = Math.max(0f, Math.min(100, percent)) / 100f;
        float fillH = bodyH * clamped;
        float fillTop = h - fillH;

        int saveCount = canvas.save();
        Path clip = new Path();
        clip.addRoundRect(body, radius, radius, Path.Direction.CW);
        canvas.clipPath(clip);
        if (fillH > 0f) {
            Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            fillPaint.setColor(accentColor);
            float effectiveTop = Math.min(fillTop, h - Math.max(fillH, w * 0.24f));
            RectF fillRect = new RectF(0, effectiveTop, w, h);
            canvas.drawRoundRect(fillRect, radius * 0.65f, radius * 0.65f, fillPaint);
        }
        canvas.restoreToCount(saveCount);

        if (charging) {
            float boltY = topOffset + bodyH * 0.30f;
            boolean covered = fillTop <= boltY;
            drawBolt(canvas, w / 2f, boltY, Math.min(w * 0.34f, bodyH * 0.22f),
                    covered ? onAccentColor : accentColor);
        }

        if (showPercentText) {
            String label = percent + "%";
            Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextAlign(Paint.Align.CENTER);
            float textSize = Math.min(w * 0.34f, bodyH * 0.22f);
            textPaint.setTextSize(textSize);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float labelY = charging ? (topOffset + bodyH * 0.66f) : (topOffset + bodyH * 0.54f);
            float baseline = labelY - (fm.ascent + fm.descent) / 2f;
            boolean covered = fillTop <= labelY;
            textPaint.setColor(covered ? onAccentColor : onTrackColor);
            canvas.drawText(label, w / 2f, baseline, textPaint);
        }

        return bmp;
    }

    /**
     * Five-segment Material You battery bar with crisp rounded capsules.
     */
    public static Bitmap renderSegmentedBar(
            int widthPx,
            int heightPx,
            int percent,
            boolean charging,
            boolean showPercentText,
            int accentColor,
            int trackColor,
            int textColor) {
        int w = Math.max(100, widthPx);
        int h = Math.max(24, heightPx);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);

        float reservedRight = 0f;
        if (showPercentText) {
            String label = (charging ? "⚡" : "") + percent + "%";
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            tp.setTextSize(h * 0.56f);
            tp.setColor(textColor);
            tp.setTextAlign(Paint.Align.RIGHT);
            Paint.FontMetrics fm = tp.getFontMetrics();
            float cy = h / 2f - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, w - 2f, cy, tp);
            reservedRight = tp.measureText(label) + h * 0.42f;
        }

        int segments = 5;
        float barAreaW = Math.max(40f, w - reservedRight);
        float gap = Math.max(4f, barAreaW * 0.03f);
        float segW = (barAreaW - gap * (segments - 1)) / segments;
        float segH = h * 0.62f;
        float top = (h - segH) / 2f;
        float radius = segH / 2f;

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(trackColor);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(accentColor);

        float pct = Math.max(0f, Math.min(100, percent));
        for (int i = 0; i < segments; i++) {
            float left = i * (segW + gap);
            RectF r = new RectF(left, top, left + segW, top + segH);
            canvas.drawRoundRect(r, radius, radius, trackPaint);

            float segStart = i * (100f / segments);
            float segEnd = (i + 1) * (100f / segments);
            if (pct > segStart) {
                float frac = Math.min(1f, (pct - segStart) / (segEnd - segStart));
                int save = canvas.save();
                Path clip = new Path();
                clip.addRoundRect(r, radius, radius, Path.Direction.CW);
                canvas.clipPath(clip);
                canvas.drawRect(left, top, left + segW * frac, top + segH, fillPaint);
                canvas.restoreToCount(save);
            }
        }

        return bmp;
    }

    /**
     * Compact horizontal progress pill used for Storage and RAM rows in 2x2 cards.
     */
    public static Bitmap renderMiniBar(
            int widthPx,
            int heightPx,
            int percent,
            int accentColor,
            int trackColor) {
        return renderHorizontalPill(
                Math.max(80, widthPx),
                Math.max(12, heightPx),
                percent,
                false,
                false,
                accentColor,
                trackColor,
                accentColor,
                trackColor);
    }

    private static void drawBolt(Canvas canvas, float cx, float cy, float size, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);

        float hw = size * 0.34f;
        float hh = size * 0.50f;
        Path path = new Path();
        path.moveTo(cx + hw * 0.25f, cy - hh);
        path.lineTo(cx - hw, cy + hh * 0.08f);
        path.lineTo(cx - hw * 0.06f, cy + hh * 0.08f);
        path.lineTo(cx - hw * 0.28f, cy + hh);
        path.lineTo(cx + hw, cy - hh * 0.12f);
        path.lineTo(cx + hw * 0.06f, cy - hh * 0.12f);
        path.close();
        canvas.drawPath(path, p);
    }
}
