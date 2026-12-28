package dev.pulsewidgets.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.TextClock;
import android.widget.TextView;

/**
 * Builds RemoteViews for home screen & lock screen widgets (with API 31+ instant light/dark
 * switching) as well as live in-app preview Views for MainActivity and ConfigActivity.
 */
public final class WidgetRenderer {

    private WidgetRenderer() {
    }

    private static void setScaledBitmap(RemoteViews rv, int viewId, Bitmap bmp, float scale) {
        if (bmp != null) {
            bmp.setDensity(Math.round(scale * DisplayMetrics.DENSITY_DEFAULT));
            rv.setImageViewBitmap(viewId, bmp);
        }
    }

    public static RemoteViews buildRemoteViews(
            Context ctx,
            int appWidgetId,
            WidgetConfig cfg,
            DeviceStats stats,
            Bundle options) {
        if (Build.VERSION.SDK_INT >= 31) {
            RemoteViews light = buildSingleMode(
                    ThemePalette.contextForNightMode(ctx, false),
                    ctx, appWidgetId, cfg, stats, options, false);
            RemoteViews dark = buildSingleMode(
                    ThemePalette.contextForNightMode(ctx, true),
                    ctx, appWidgetId, cfg, stats, options, true);
            return new RemoteViews(light, dark);
        }
        ThemePalette pal = ThemePalette.from(ctx);
        return buildSingleMode(ctx, ctx, appWidgetId, cfg, stats, options, pal.isDark);
    }

    private static RemoteViews buildSingleMode(
            Context themedCtx,
            Context appCtx,
            int appWidgetId,
            WidgetConfig cfg,
            DeviceStats stats,
            Bundle options,
            boolean dark) {
        ThemePalette pal = ThemePalette.forNightMode(appCtx, dark);
        float density = appCtx.getResources().getDisplayMetrics().density;

        int layoutId = chooseLayout(cfg);
        RemoteViews rv = new RemoteViews(appCtx.getPackageName(), layoutId);

        // Background: explicitly clear background color when transparent so launchers never show a box
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT) {
            rv.setInt(R.id.widget_root, "setBackgroundResource", 0);
            rv.setInt(R.id.widget_root, "setBackgroundColor", Color.TRANSPARENT);
        } else {
            rv.setInt(R.id.widget_root, "setBackgroundResource", backgroundDrawable(cfg));
        }

        // Text colors explicitly synced for light/dark dual RemoteViews
        ThemePalette.ResolvedAccents acc = pal.resolveAccents(appCtx, cfg.colorSource);
        int primaryText = pal.textPrimary;
        int secondaryText = pal.textSecondary;
        int accent = pal.accentColor(appCtx, cfg, stats.batteryPercent, stats.isCharging);
        int track = pal.trackColor(cfg);
        int onAccent = pal.contrastTextOn(accent);

        // Configure Time & Date TextClocks
        if (cfg.showTime) {
            rv.setViewVisibility(R.id.clock_time, View.VISIBLE);
            applyClockFormat(rv, R.id.clock_time, cfg);
            rv.setTextColor(R.id.clock_time, primaryText);
            float timeSp = chooseTimeSizeSp(cfg, options);
            rv.setTextViewTextSize(R.id.clock_time, TypedValue.COMPLEX_UNIT_SP, timeSp);
        } else {
            rv.setViewVisibility(R.id.clock_time, View.GONE);
        }

        if (cfg.showDate) {
            rv.setViewVisibility(R.id.clock_date, View.VISIBLE);
            String dateFmt = chooseDateFormat(cfg);
            rv.setCharSequence(R.id.clock_date, "setFormat12Hour", dateFmt);
            rv.setCharSequence(R.id.clock_date, "setFormat24Hour", dateFmt);
            rv.setTextColor(R.id.clock_date, secondaryText);
        } else {
            rv.setViewVisibility(R.id.clock_date, View.GONE);
        }

        // Compute pixel scale for crisp high-DPI gauges
        float scale = Math.max(2.0f, Math.min(3.5f, density));
        int gaugeBoxDp = estimateGaugeDp(cfg, options);

        // Bind layout-specific elements
        if (layoutId == R.layout.widget_1x1_stack) {
            bind1x1Stack(rv, cfg, stats, pal, accent, track, onAccent, primaryText, secondaryText, scale);
        } else if (layoutId == R.layout.widget_1x1_row) {
            bind1x1Row(rv, cfg, stats, pal, accent, track, onAccent, primaryText, secondaryText, scale);
        } else if (layoutId == R.layout.widget_2x1_row) {
            bind2x1Row(rv, cfg, stats, pal, accent, track, onAccent, primaryText, secondaryText, scale, gaugeBoxDp);
        } else if (layoutId == R.layout.widget_2x1_stack) {
            bind2x1Stack(rv, cfg, stats, pal, accent, track, onAccent, primaryText, secondaryText, scale);
        } else {
            bind2x2Card(rv, cfg, stats, pal, accent, acc.secondary, acc.tertiary, track, onAccent, primaryText, secondaryText, scale);
        }

        // Attach click PendingIntent
        PendingIntent pi = buildClickIntent(appCtx, appWidgetId, cfg);
        rv.setOnClickPendingIntent(R.id.widget_root, pi);

        return rv;
    }

    private static void bind1x1Stack(
            RemoteViews rv, WidgetConfig cfg, DeviceStats stats, ThemePalette pal,
            int accent, int track, int onAccent, int primaryText, int secondaryText, float scale) {
        rv.setViewVisibility(R.id.battery_gauge_top, View.GONE);
        rv.setViewVisibility(R.id.battery_gauge_bottom, View.GONE);
        rv.setViewVisibility(R.id.battery_chip, View.GONE);

        if (cfg.showBattery) {
            if (cfg.batteryStyle == WidgetConfig.BATTERY_RING) {
                int dp = (!cfg.showTime && !cfg.showDate) ? 58 : (cfg.showTime && cfg.showDate ? 34 : 40);
                int px = Math.round(dp * scale);
                Bitmap bmp = GaugeRenderer.renderRing(px, stats.batteryPercent, stats.isCharging,
                        cfg.showBatteryPercent, accent, track, primaryText, 0.13f);
                setScaledBitmap(rv, R.id.battery_gauge_top, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_top, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) {
                int wDp = (!cfg.showTime && !cfg.showDate) ? 34 : 26;
                int hDp = (!cfg.showTime && !cfg.showDate) ? 56 : 38;
                Bitmap bmp = GaugeRenderer.renderVerticalPill(
                        Math.round(wDp * scale), Math.round(hDp * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_top, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_top, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H) {
                int wDp = 58;
                int hDp = cfg.showBatteryPercent ? 16 : 10;
                Bitmap bmp = GaugeRenderer.renderHorizontalPill(
                        Math.round(wDp * scale), Math.round(hDp * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_bottom, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_bottom, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED) {
                int wDp = 58;
                int hDp = 15;
                Bitmap bmp = GaugeRenderer.renderSegmentedBar(
                        Math.round(wDp * scale), Math.round(hDp * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_bottom, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_bottom, View.VISIBLE);
            } else {
                String txt = (stats.isCharging ? "⚡ " : "") + stats.batteryPercent + "%";
                rv.setTextViewText(R.id.battery_chip, txt);
                rv.setTextColor(R.id.battery_chip, pal.onPrimaryContainer);
                rv.setInt(R.id.battery_chip, "setBackgroundResource", R.drawable.bg_chip_surface);
                rv.setViewVisibility(R.id.battery_chip, View.VISIBLE);
            }
        }

        String compactStats = buildCompactStatsLine(cfg, stats, true);
        if (!compactStats.isEmpty()) {
            rv.setTextViewText(R.id.stats_line, compactStats);
            rv.setTextColor(R.id.stats_line, secondaryText);
            rv.setViewVisibility(R.id.stats_line, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.stats_line, View.GONE);
        }
    }

    private static void bind1x1Row(
            RemoteViews rv, WidgetConfig cfg, DeviceStats stats, ThemePalette pal,
            int accent, int track, int onAccent, int primaryText, int secondaryText, float scale) {
        if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) {
            Bitmap bmp = GaugeRenderer.renderVerticalPill(
                    Math.round(24 * scale), Math.round(52 * scale),
                    stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                    accent, track, onAccent, primaryText);
            setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
            rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
        } else if (cfg.showBattery) {
            int px = Math.round(36 * scale);
            Bitmap bmp = GaugeRenderer.renderRing(px, stats.batteryPercent, stats.isCharging,
                    cfg.showBatteryPercent, accent, track, primaryText, 0.14f);
            setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
            rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.battery_gauge_right, View.GONE);
        }

        String compactStats = buildCompactStatsLine(cfg, stats, true);
        if (!compactStats.isEmpty()) {
            rv.setTextViewText(R.id.stats_line, compactStats);
            rv.setTextColor(R.id.stats_line, secondaryText);
            rv.setViewVisibility(R.id.stats_line, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.stats_line, View.GONE);
        }
    }

    private static void bind2x1Row(
            RemoteViews rv, WidgetConfig cfg, DeviceStats stats, ThemePalette pal,
            int accent, int track, int onAccent, int primaryText, int secondaryText, float scale, int gaugeBoxDp) {
        rv.setViewVisibility(R.id.battery_gauge_right, View.GONE);
        rv.setViewVisibility(R.id.battery_chip, View.GONE);
        rv.setViewVisibility(R.id.battery_sub, View.GONE);

        if (cfg.showBattery) {
            if (cfg.batteryStyle == WidgetConfig.BATTERY_RING) {
                int px = Math.round(gaugeBoxDp * scale);
                Bitmap bmp = GaugeRenderer.renderRing(px, stats.batteryPercent, stats.isCharging,
                        cfg.showBatteryPercent, accent, track, primaryText, 0.13f);
                setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) {
                int wDp = Math.max(26, Math.round(gaugeBoxDp * 0.56f));
                int hDp = Math.max(48, gaugeBoxDp + 4);
                Bitmap bmp = GaugeRenderer.renderVerticalPill(
                        Math.round(wDp * scale), Math.round(hDp * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_CHIP) {
                String txt = (stats.isCharging ? "⚡ " : "") + stats.batteryPercent + "%";
                rv.setTextViewText(R.id.battery_chip, txt);
                rv.setTextColor(R.id.battery_chip, pal.onPrimaryContainer);
                rv.setInt(R.id.battery_chip, "setBackgroundResource", R.drawable.bg_chip_surface);
                rv.setViewVisibility(R.id.battery_chip, View.VISIBLE);
                if (cfg.showTempOrCharging) {
                    String st = stats.shortStatus();
                    if (!st.isEmpty()) {
                        rv.setTextViewText(R.id.battery_sub, st);
                        rv.setTextColor(R.id.battery_sub, secondaryText);
                        rv.setViewVisibility(R.id.battery_sub, View.VISIBLE);
                    }
                }
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H) {
                Bitmap bmp = GaugeRenderer.renderHorizontalPill(
                        Math.round(74 * scale), Math.round(22 * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED) {
                Bitmap bmp = GaugeRenderer.renderSegmentedBar(
                        Math.round(78 * scale), Math.round(20 * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
            }
        }

        String line = buildCompactStatsLine(cfg, stats, false);
        if (!line.isEmpty()) {
            rv.setTextViewText(R.id.stats_line, line);
            rv.setTextColor(R.id.stats_line, secondaryText);
            rv.setViewVisibility(R.id.stats_line, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.stats_line, View.GONE);
        }
    }

    private static void bind2x1Stack(
            RemoteViews rv, WidgetConfig cfg, DeviceStats stats, ThemePalette pal,
            int accent, int track, int onAccent, int primaryText, int secondaryText, float scale) {
        if (cfg.showTempOrCharging) {
            String st = stats.shortStatus();
            if (!st.isEmpty()) {
                rv.setTextViewText(R.id.battery_sub, st);
                rv.setTextColor(R.id.battery_sub, accent);
                rv.setViewVisibility(R.id.battery_sub, View.VISIBLE);
            } else {
                rv.setViewVisibility(R.id.battery_sub, View.GONE);
            }
        } else {
            rv.setViewVisibility(R.id.battery_sub, View.GONE);
        }

        if (cfg.showBattery) {
            if (cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED) {
                Bitmap bmp = GaugeRenderer.renderSegmentedBar(
                        Math.round(168 * scale), Math.round(20 * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_wide, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_wide, View.VISIBLE);
            } else {
                Bitmap bmp = GaugeRenderer.renderHorizontalPill(
                        Math.round(168 * scale), Math.round((cfg.showBatteryPercent ? 20 : 12) * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_wide, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_wide, View.VISIBLE);
            }
        } else {
            rv.setViewVisibility(R.id.battery_gauge_wide, View.GONE);
        }

        String line = buildCompactStatsLine(cfg, stats, false);
        if (!line.isEmpty()) {
            rv.setTextViewText(R.id.stats_line, line);
            rv.setTextColor(R.id.stats_line, secondaryText);
            rv.setViewVisibility(R.id.stats_line, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.stats_line, View.GONE);
        }
    }

    private static void bind2x2Card(
            RemoteViews rv, WidgetConfig cfg, DeviceStats stats, ThemePalette pal,
            int accent, int secColor, int tertColor, int track, int onAccent, int primaryText, int secondaryText, float scale) {
        rv.setViewVisibility(R.id.battery_gauge_right, View.GONE);
        rv.setViewVisibility(R.id.battery_gauge_wide, View.GONE);
        rv.setViewVisibility(R.id.battery_chip, View.GONE);

        if (cfg.showTempOrCharging && cfg.showBattery) {
            String st = stats.statusDetail();
            if (!st.isEmpty()) {
                rv.setTextViewText(R.id.battery_sub, st);
                rv.setTextColor(R.id.battery_sub, accent);
                rv.setViewVisibility(R.id.battery_sub, View.VISIBLE);
            } else {
                rv.setViewVisibility(R.id.battery_sub, View.GONE);
            }
        } else {
            rv.setViewVisibility(R.id.battery_sub, View.GONE);
        }

        if (cfg.showBattery) {
            if (cfg.batteryStyle == WidgetConfig.BATTERY_RING) {
                Bitmap bmp = GaugeRenderer.renderRing(
                        Math.round(54 * scale), stats.batteryPercent, stats.isCharging,
                        cfg.showBatteryPercent, accent, track, primaryText, 0.13f);
                setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) {
                Bitmap bmp = GaugeRenderer.renderVerticalPill(
                        Math.round(34 * scale), Math.round(64 * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_right, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_right, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_CHIP) {
                String txt = (stats.isCharging ? "⚡ " : "") + stats.batteryPercent + "%";
                rv.setTextViewText(R.id.battery_chip, txt);
                rv.setTextColor(R.id.battery_chip, pal.onPrimaryContainer);
                rv.setInt(R.id.battery_chip, "setBackgroundResource", R.drawable.bg_chip_surface);
                rv.setViewVisibility(R.id.battery_chip, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H) {
                Bitmap bmp = GaugeRenderer.renderHorizontalPill(
                        Math.round(180 * scale), Math.round((cfg.showBatteryPercent ? 22 : 12) * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_wide, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_wide, View.VISIBLE);
            } else if (cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED) {
                Bitmap bmp = GaugeRenderer.renderSegmentedBar(
                        Math.round(180 * scale), Math.round(22 * scale),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, primaryText);
                setScaledBitmap(rv, R.id.battery_gauge_wide, bmp, scale);
                rv.setViewVisibility(R.id.battery_gauge_wide, View.VISIBLE);
            }
        }

        boolean hasStats = cfg.showStorage || cfg.showRam;
        rv.setViewVisibility(R.id.stats_container, hasStats ? View.VISIBLE : View.GONE);
        if (cfg.showStorage) {
            rv.setViewVisibility(R.id.storage_row, View.VISIBLE);
            rv.setTextViewText(R.id.storage_label, stats.storageUsedPercent + "%");
            rv.setTextColor(R.id.storage_label, primaryText);
            Bitmap sbmp = GaugeRenderer.renderMiniBar(
                    Math.round(170 * scale), Math.round(9 * scale),
                    stats.storageUsedPercent, secColor, track);
            setScaledBitmap(rv, R.id.storage_bar, sbmp, scale);
        } else {
            rv.setViewVisibility(R.id.storage_row, View.GONE);
        }

        if (cfg.showRam) {
            rv.setViewVisibility(R.id.ram_row, View.VISIBLE);
            rv.setTextViewText(R.id.ram_label, stats.ramUsedPercent + "%");
            rv.setTextColor(R.id.ram_label, primaryText);
            Bitmap rbmp = GaugeRenderer.renderMiniBar(
                    Math.round(170 * scale), Math.round(9 * scale),
                    stats.ramUsedPercent, tertColor, track);
            setScaledBitmap(rv, R.id.ram_bar, rbmp, scale);
        } else {
            rv.setViewVisibility(R.id.ram_row, View.GONE);
        }
    }

    /**
     * Renders an accurate in-app preview View matching the selected widget config and light/dark mode.
     */
    public static View buildPreviewView(Context ctx, WidgetConfig cfg, DeviceStats stats, boolean dark) {
        Context themed = ThemePalette.contextForNightMode(ctx, dark);
        ThemePalette pal = ThemePalette.forNightMode(ctx, dark);
        float d = ctx.getResources().getDisplayMetrics().density;

        int wDp = cfg.sizeClass == WidgetConfig.SIZE_1X1 ? 92 : (cfg.sizeClass == WidgetConfig.SIZE_2X1 ? 210 : 210);
        int hDp = cfg.sizeClass == WidgetConfig.SIZE_2X2 ? 176 : 92;

        FrameLayout root = new FrameLayout(themed);
        FrameLayout.LayoutParams rootLp = new FrameLayout.LayoutParams(
                Math.round(wDp * d), Math.round(hDp * d));
        rootLp.gravity = Gravity.CENTER;
        root.setLayoutParams(rootLp);

        int bgColor;
        int strokeColor = Color.TRANSPARENT;
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TONAL) {
            bgColor = pal.surfaceTonal;
        } else if (cfg.surfaceStyle == WidgetConfig.SURFACE_GLASS) {
            bgColor = dark ? 0xB8191A1D : 0xCCF8F8FA;
            strokeColor = dark ? 0x55FFFFFF : 0x44000000;
        } else if (cfg.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT) {
            bgColor = Color.TRANSPARENT;
            strokeColor = dark ? 0x33FFFFFF : 0x22000000;
        } else {
            bgColor = pal.surface;
        }
        float radiusDp = cfg.cornerStyle == WidgetConfig.CORNER_PILL ? 36
                : (cfg.cornerStyle == WidgetConfig.CORNER_SOFT ? 14 : 24);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(radiusDp * d);
        if (strokeColor != Color.TRANSPARENT) {
            bg.setStroke(Math.max(1, Math.round(1 * d)), strokeColor);
        }
        root.setBackground(bg);
        int pad = Math.round((cfg.sizeClass == WidgetConfig.SIZE_1X1 ? 8 : 14) * d);
        root.setPadding(pad, Math.round(10 * d), pad, Math.round(10 * d));

        ThemePalette.ResolvedAccents acc = pal.resolveAccents(ctx, cfg.colorSource);
        int accent = pal.accentColor(ctx, cfg, stats.batteryPercent, stats.isCharging);
        int track = pal.trackColor(cfg);
        int onAccent = pal.contrastTextOn(accent);

        if (cfg.sizeClass == WidgetConfig.SIZE_1X1) {
            if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V && (cfg.showTime || cfg.showDate) && cfg.showBattery) {
                LinearLayout row = new LinearLayout(themed);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout left = new LinearLayout(themed);
                left.setOrientation(LinearLayout.VERTICAL);
                left.setGravity(Gravity.CENTER_VERTICAL);
                if (cfg.showTime) left.addView(makeClock(themed, cfg, pal.textPrimary, 16, true));
                if (cfg.showDate) left.addView(makeDate(themed, cfg, pal.textSecondary, 9));
                String cs = buildCompactStatsLine(cfg, stats, true);
                if (!cs.isEmpty()) left.addView(makeText(themed, cs, pal.textSecondary, 8, false));
                row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                ImageView iv = new ImageView(themed);
                iv.setImageBitmap(GaugeRenderer.renderVerticalPill(
                        Math.round(28 * 3f), Math.round(60 * 3f), stats.batteryPercent, stats.isCharging,
                        cfg.showBatteryPercent, accent, track, onAccent, pal.textPrimary));
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(Math.round(28 * d), Math.round(60 * d));
                ivLp.leftMargin = Math.round(4 * d);
                row.addView(iv, ivLp);
                root.addView(row, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } else {
                LinearLayout col = new LinearLayout(themed);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER);

                if (cfg.showBattery && (cfg.batteryStyle == WidgetConfig.BATTERY_RING || cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V)) {
                    ImageView iv = new ImageView(themed);
                    int sDp = (!cfg.showTime && !cfg.showDate) ? 62 : 42;
                    if (cfg.batteryStyle == WidgetConfig.BATTERY_RING) {
                        iv.setImageBitmap(GaugeRenderer.renderRing(Math.round(sDp * 3f), stats.batteryPercent,
                                stats.isCharging, cfg.showBatteryPercent, accent, track, pal.textPrimary, 0.13f));
                        col.addView(iv, new LinearLayout.LayoutParams(Math.round(sDp * d), Math.round(sDp * d)));
                    } else {
                        iv.setImageBitmap(GaugeRenderer.renderVerticalPill(Math.round(34 * 3f), Math.round(60 * 3f),
                                stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                                accent, track, onAccent, pal.textPrimary));
                        col.addView(iv, new LinearLayout.LayoutParams(Math.round(34 * d), Math.round(60 * d)));
                    }
                }
                if (cfg.showTime) {
                    TextClock tc = makeClock(themed, cfg, pal.textPrimary, cfg.showDate ? 16 : 20, true);
                    col.addView(tc);
                }
                if (cfg.showDate) col.addView(makeDate(themed, cfg, pal.textSecondary, 10));
                if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H) {
                    ImageView iv = new ImageView(themed);
                    int pillHDp = cfg.showBatteryPercent ? 16 : 10;
                    iv.setImageBitmap(GaugeRenderer.renderHorizontalPill(Math.round(68 * 3f), Math.round(pillHDp * 3f),
                            stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                            accent, track, onAccent, pal.textPrimary));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(68 * d), Math.round(pillHDp * d));
                    lp.topMargin = Math.round(4 * d);
                    col.addView(iv, lp);
                } else if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED) {
                    ImageView iv = new ImageView(themed);
                    iv.setImageBitmap(GaugeRenderer.renderSegmentedBar(Math.round(68 * 3f), Math.round(15 * 3f),
                            stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                            accent, track, pal.textPrimary));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(68 * d), Math.round(15 * d));
                    lp.topMargin = Math.round(4 * d);
                    col.addView(iv, lp);
                } else if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_CHIP) {
                    TextView chip = makeChip(themed, (stats.isCharging ? "⚡ " : "") + stats.batteryPercent + "%", pal, d);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = Math.round(3 * d);
                    col.addView(chip, lp);
                }
                String cs = buildCompactStatsLine(cfg, stats, true);
                if (!cs.isEmpty()) col.addView(makeText(themed, cs, pal.textSecondary, 9, false));
                root.addView(col, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        } else if (cfg.sizeClass == WidgetConfig.SIZE_2X1) {
            if (cfg.showBattery && (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H || cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED)) {
                LinearLayout col = new LinearLayout(themed);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout top = new LinearLayout(themed);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(Gravity.BOTTOM);
                if (cfg.showTime) top.addView(makeClock(themed, cfg, pal.textPrimary, 24, true));
                if (cfg.showDate) {
                    TextClock dc = makeDate(themed, cfg, pal.textSecondary, 11);
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    dlp.leftMargin = Math.round(8 * d);
                    dlp.bottomMargin = Math.round(2 * d);
                    top.addView(dc, dlp);
                }
                if (cfg.showTempOrCharging && !stats.shortStatus().isEmpty()) {
                    TextView tv = makeText(themed, stats.shortStatus(), accent, 10, true);
                    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    tlp.bottomMargin = Math.round(2 * d);
                    top.addView(tv, tlp);
                }
                col.addView(top);
                ImageView iv = new ImageView(themed);
                int barHDp = cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED ? 20 : (cfg.showBatteryPercent ? 20 : 12);
                iv.setImageBitmap(cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED
                        ? GaugeRenderer.renderSegmentedBar(Math.round(180 * 3f), Math.round(barHDp * 3f),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent, accent, track, pal.textPrimary)
                        : GaugeRenderer.renderHorizontalPill(Math.round(180 * 3f), Math.round(barHDp * 3f),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent, accent, track, onAccent, pal.textPrimary));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.round(barHDp * d));
                lp.topMargin = Math.round(6 * d);
                col.addView(iv, lp);
                String cs = buildCompactStatsLine(cfg, stats, false);
                if (!cs.isEmpty()) {
                    TextView st = makeText(themed, cs, pal.textSecondary, 9, false);
                    LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    slp.topMargin = Math.round(3 * d);
                    col.addView(st, slp);
                }
                root.addView(col, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } else {
                LinearLayout row = new LinearLayout(themed);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout left = new LinearLayout(themed);
                left.setOrientation(LinearLayout.VERTICAL);
                if (cfg.showTime) left.addView(makeClock(themed, cfg, pal.textPrimary, 26, true));
                if (cfg.showDate) left.addView(makeDate(themed, cfg, pal.textSecondary, 11));
                String cs = buildCompactStatsLine(cfg, stats, false);
                if (!cs.isEmpty()) left.addView(makeText(themed, cs, pal.textSecondary, 10, false));
                row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (cfg.showBattery) {
                    if (cfg.batteryStyle == WidgetConfig.BATTERY_RING) {
                        ImageView iv = new ImageView(themed);
                        iv.setImageBitmap(GaugeRenderer.renderRing(Math.round(52 * 3f), stats.batteryPercent,
                                stats.isCharging, cfg.showBatteryPercent, accent, track, pal.textPrimary, 0.13f));
                        row.addView(iv, new LinearLayout.LayoutParams(Math.round(52 * d), Math.round(52 * d)));
                    } else if (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) {
                        ImageView iv = new ImageView(themed);
                        iv.setImageBitmap(GaugeRenderer.renderVerticalPill(Math.round(32 * 3f), Math.round(60 * 3f),
                                stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                                accent, track, onAccent, pal.textPrimary));
                        row.addView(iv, new LinearLayout.LayoutParams(Math.round(32 * d), Math.round(60 * d)));
                    } else {
                        row.addView(makeChip(themed, (stats.isCharging ? "⚡ " : "") + stats.batteryPercent + "%", pal, d));
                    }
                }
                root.addView(row, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        } else {
            // 2x2 preview
            LinearLayout col = new LinearLayout(themed);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout top = new LinearLayout(themed);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout left = new LinearLayout(themed);
            left.setOrientation(LinearLayout.VERTICAL);
            if (cfg.showTime) left.addView(makeClock(themed, cfg, pal.textPrimary, 30, true));
            if (cfg.showDate) left.addView(makeDate(themed, cfg, pal.textSecondary, 11));
            if (cfg.showTempOrCharging && cfg.showBattery && !stats.statusDetail().isEmpty()) {
                left.addView(makeText(themed, stats.statusDetail(), accent, 10, true));
            }
            top.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_RING) {
                ImageView iv = new ImageView(themed);
                iv.setImageBitmap(GaugeRenderer.renderRing(Math.round(52 * 3f), stats.batteryPercent,
                        stats.isCharging, cfg.showBatteryPercent, accent, track, pal.textPrimary, 0.13f));
                top.addView(iv, new LinearLayout.LayoutParams(Math.round(52 * d), Math.round(52 * d)));
            } else if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) {
                ImageView iv = new ImageView(themed);
                iv.setImageBitmap(GaugeRenderer.renderVerticalPill(Math.round(32 * 3f), Math.round(62 * 3f),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent,
                        accent, track, onAccent, pal.textPrimary));
                top.addView(iv, new LinearLayout.LayoutParams(Math.round(32 * d), Math.round(62 * d)));
            } else if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_CHIP) {
                top.addView(makeChip(themed, (stats.isCharging ? "⚡ " : "") + stats.batteryPercent + "%", pal, d));
            }
            col.addView(top);

            if (cfg.showBattery && (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H || cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED)) {
                ImageView iv = new ImageView(themed);
                int cardBarHDp = cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED ? 20 : (cfg.showBatteryPercent ? 20 : 12);
                iv.setImageBitmap(cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED
                        ? GaugeRenderer.renderSegmentedBar(Math.round(180 * 3f), Math.round(cardBarHDp * 3f),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent, accent, track, pal.textPrimary)
                        : GaugeRenderer.renderHorizontalPill(Math.round(180 * 3f), Math.round(cardBarHDp * 3f),
                        stats.batteryPercent, stats.isCharging, cfg.showBatteryPercent, accent, track, onAccent, pal.textPrimary));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.round(cardBarHDp * d));
                lp.topMargin = Math.round(10 * d);
                col.addView(iv, lp);
            }
            if (cfg.showStorage) {
                col.addView(makeMiniStatRow(themed, "STORAGE", stats.storageUsedPercent, acc.secondary, track, pal.textPrimary, pal.textSecondary, d));
            }
            if (cfg.showRam) {
                col.addView(makeMiniStatRow(themed, "MEMORY", stats.ramUsedPercent, acc.tertiary, track, pal.textPrimary, pal.textSecondary, d));
            }
            root.addView(col, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return root;
    }

    private static View makeMiniStatRow(Context ctx, String label, int pct, int accent, int track,
                                        int primaryText, int secondaryText, float d) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Math.round(8 * d);
        box.setLayoutParams(blp);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        TextView l = makeText(ctx, label, secondaryText, 9, true);
        hdr.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(makeText(ctx, pct + "%", primaryText, 9, true));
        box.addView(hdr);

        ImageView bar = new ImageView(ctx);
        bar.setScaleType(ImageView.ScaleType.FIT_XY);
        bar.setImageBitmap(GaugeRenderer.renderMiniBar(Math.round(170 * 2.5f), Math.round(9 * 2.5f), pct, accent, track));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(8 * d));
        lp.topMargin = Math.round(3 * d);
        box.addView(bar, lp);
        return box;
    }

    private static TextClock makeClock(Context ctx, WidgetConfig cfg, int color, float sp, boolean bold) {
        TextClock tc = new TextClock(ctx);
        tc.setIncludeFontPadding(false);
        tc.setTextColor(color);
        tc.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) tc.setTypeface(tc.getTypeface(), android.graphics.Typeface.BOLD);
        String f12 = cfg.showAmPm ? "h:mm a" : "h:mm";
        String f24 = "HH:mm";
        if (cfg.clockFormat == WidgetConfig.CLOCK_12H) {
            tc.setFormat12Hour(f12);
            tc.setFormat24Hour(f12);
        } else if (cfg.clockFormat == WidgetConfig.CLOCK_24H) {
            tc.setFormat12Hour(f24);
            tc.setFormat24Hour(f24);
        } else {
            tc.setFormat12Hour(f12);
            tc.setFormat24Hour(f24);
        }
        tc.setMaxLines(1);
        return tc;
    }

    private static TextClock makeDate(Context ctx, WidgetConfig cfg, int color, float sp) {
        TextClock dc = new TextClock(ctx);
        dc.setIncludeFontPadding(false);
        dc.setTextColor(color);
        dc.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        String fmt = chooseDateFormat(cfg);
        dc.setFormat12Hour(fmt);
        dc.setFormat24Hour(fmt);
        dc.setMaxLines(1);
        dc.setEllipsize(TextUtils.TruncateAt.END);
        return dc;
    }

    private static TextView makeText(Context ctx, String text, int color, float sp, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setIncludeFontPadding(false);
        tv.setMaxLines(1);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        if (bold) tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        return tv;
    }

    private static TextView makeChip(Context ctx, String text, ThemePalette pal, float d) {
        TextView tv = makeText(ctx, text, pal.onPrimaryContainer, 11, true);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(pal.primaryContainer);
        gd.setCornerRadius(999 * d);
        tv.setBackground(gd);
        tv.setPadding(Math.round(9 * d), Math.round(4 * d), Math.round(9 * d), Math.round(4 * d));
        return tv;
    }

    private static int chooseLayout(WidgetConfig cfg) {
        if (cfg.sizeClass == WidgetConfig.SIZE_1X1) {
            if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V
                    && (cfg.showTime || cfg.showDate)) {
                return R.layout.widget_1x1_row;
            }
            return R.layout.widget_1x1_stack;
        }
        if (cfg.sizeClass == WidgetConfig.SIZE_2X1) {
            if (cfg.showBattery && (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H
                    || cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED)) {
                return R.layout.widget_2x1_stack;
            }
            return R.layout.widget_2x1_row;
        }
        return R.layout.widget_2x2_card;
    }

    private static int backgroundDrawable(WidgetConfig cfg) {
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT) {
            return R.drawable.bg_transparent;
        }
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TONAL) {
            if (cfg.cornerStyle == WidgetConfig.CORNER_PILL) return R.drawable.bg_tonal_pill;
            if (cfg.cornerStyle == WidgetConfig.CORNER_SOFT) return R.drawable.bg_tonal_soft;
            return R.drawable.bg_tonal_rounded;
        }
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_GLASS) {
            if (cfg.cornerStyle == WidgetConfig.CORNER_PILL) return R.drawable.bg_glass_pill;
            if (cfg.cornerStyle == WidgetConfig.CORNER_SOFT) return R.drawable.bg_glass_soft;
            return R.drawable.bg_glass_rounded;
        }
        if (cfg.cornerStyle == WidgetConfig.CORNER_PILL) return R.drawable.bg_surface_pill;
        if (cfg.cornerStyle == WidgetConfig.CORNER_SOFT) return R.drawable.bg_surface_soft;
        return R.drawable.bg_surface_rounded;
    }

    private static void applyClockFormat(RemoteViews rv, int viewId, WidgetConfig cfg) {
        String f12 = cfg.showAmPm ? "h:mm a" : "h:mm";
        String f24 = "HH:mm";
        if (cfg.clockFormat == WidgetConfig.CLOCK_12H) {
            rv.setCharSequence(viewId, "setFormat12Hour", f12);
            rv.setCharSequence(viewId, "setFormat24Hour", f12);
        } else if (cfg.clockFormat == WidgetConfig.CLOCK_24H) {
            rv.setCharSequence(viewId, "setFormat12Hour", f24);
            rv.setCharSequence(viewId, "setFormat24Hour", f24);
        } else {
            rv.setCharSequence(viewId, "setFormat12Hour", f12);
            rv.setCharSequence(viewId, "setFormat24Hour", f24);
        }
    }

    private static String chooseDateFormat(WidgetConfig cfg) {
        if (cfg.sizeClass == WidgetConfig.SIZE_1X1) {
            return cfg.showDayOfWeek ? "EEE d" : "MMM d";
        }
        return cfg.showDayOfWeek ? "EEE, MMM d" : "MMM d";
    }

    private static float chooseTimeSizeSp(WidgetConfig cfg, Bundle options) {
        int minH = options != null ? options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) : 0;
        if (cfg.sizeClass == WidgetConfig.SIZE_1X1) {
            if (cfg.showDate && cfg.showBattery) return 14f;
            if (cfg.showBattery && cfg.batteryStyle == WidgetConfig.BATTERY_PILL_V) return 15f;
            return 18f;
        }
        if (cfg.sizeClass == WidgetConfig.SIZE_2X1) {
            if (minH >= 85) return 30f;
            return (cfg.batteryStyle == WidgetConfig.BATTERY_PILL_H || cfg.batteryStyle == WidgetConfig.BATTERY_SEGMENTED)
                    ? 23f : 26f;
        }
        return minH >= 150 ? 34f : 30f;
    }

    private static int estimateGaugeDp(WidgetConfig cfg, Bundle options) {
        int minH = options != null ? options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) : 0;
        if (minH >= 80) return 56;
        return 48;
    }

    private static String buildCompactStatsLine(WidgetConfig cfg, DeviceStats stats, boolean ultraCompact) {
        StringBuilder sb = new StringBuilder();
        if (cfg.showTempOrCharging && cfg.showBattery) {
            String st = ultraCompact ? (stats.isCharging ? "⚡" : (stats.batteryTempC > 0 ? Math.round(stats.batteryTempC) + "°" : "")) : stats.shortStatus();
            if (!st.isEmpty()) sb.append(st);
        }
        if (cfg.showStorage) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(ultraCompact ? "S:" : "Stg ").append(stats.storageUsedPercent).append("%");
        }
        if (cfg.showRam) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(ultraCompact ? "R:" : "RAM ").append(stats.ramUsedPercent).append("%");
        }
        return sb.toString();
    }

    private static PendingIntent buildClickIntent(Context ctx, int appWidgetId, WidgetConfig cfg) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        if (cfg.tapAction == WidgetConfig.TAP_REFRESH) {
            Intent refresh = new Intent(ctx, BaseWidgetProvider.providerClassForSize(cfg.sizeClass));
            refresh.setAction(BaseWidgetProvider.ACTION_REFRESH);
            refresh.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
            return PendingIntent.getBroadcast(ctx, 1000 + appWidgetId, refresh, flags);
        }
        if (cfg.tapAction == WidgetConfig.TAP_CLOCK) {
            Intent clock = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
            clock.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return PendingIntent.getActivity(ctx, 2000 + appWidgetId, clock, flags);
        }
        if (cfg.tapAction == WidgetConfig.TAP_BATTERY) {
            Intent batt = new Intent(Intent.ACTION_POWER_USAGE_SUMMARY);
            batt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return PendingIntent.getActivity(ctx, 3000 + appWidgetId, batt, flags);
        }
        Intent config = new Intent(ctx, ConfigActivity.class);
        config.setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);
        config.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        config.putExtra(ConfigActivity.EXTRA_SIZE_CLASS, cfg.sizeClass);
        config.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, appWidgetId, config, flags);
    }
}
