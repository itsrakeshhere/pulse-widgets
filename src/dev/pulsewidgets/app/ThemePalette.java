package dev.pulsewidgets.app;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;

/**
 * Resolves Material You dynamic color tokens for light or dark mode contexts.
 */
public final class ThemePalette {

    public final int surface;
    public final int surfaceTonal;
    public final int primary;
    public final int onPrimary;
    public final int primaryContainer;
    public final int onPrimaryContainer;
    public final int secondary;
    public final int tertiary;
    public final int textPrimary;
    public final int textSecondary;
    public final int track;
    public final int batteryGood;
    public final int batteryWarn;
    public final int batteryLow;
    public final boolean isDark;

    private ThemePalette(Context ctx, boolean isDark) {
        this.isDark = isDark;
        this.surface = ctx.getColor(R.color.pw_surface);
        this.surfaceTonal = ctx.getColor(R.color.pw_surface_tonal);
        this.primary = ctx.getColor(R.color.pw_primary);
        this.onPrimary = ctx.getColor(R.color.pw_on_primary);
        this.primaryContainer = ctx.getColor(R.color.pw_primary_container);
        this.onPrimaryContainer = ctx.getColor(R.color.pw_on_primary_container);
        this.secondary = ctx.getColor(R.color.pw_secondary);
        this.tertiary = ctx.getColor(R.color.pw_tertiary);
        this.textPrimary = ctx.getColor(R.color.pw_text_primary);
        this.textSecondary = ctx.getColor(R.color.pw_text_secondary);
        this.track = ctx.getColor(R.color.pw_track);
        this.batteryGood = ctx.getColor(R.color.pw_battery_good);
        this.batteryWarn = ctx.getColor(R.color.pw_battery_warn);
        this.batteryLow = ctx.getColor(R.color.pw_battery_low);
    }

    public static Context contextForNightMode(Context base, boolean dark) {
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                | (dark ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
        return base.createConfigurationContext(config);
    }

    public static ThemePalette from(Context ctx) {
        int mode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return new ThemePalette(ctx, mode == Configuration.UI_MODE_NIGHT_YES);
    }

    public static ThemePalette forNightMode(Context base, boolean dark) {
        return new ThemePalette(contextForNightMode(base, dark), dark);
    }

    public int accentColor(WidgetConfig cfg, int batteryPercent, boolean charging) {
        if (cfg.lowBatteryWarning && !charging && batteryPercent <= 20) {
            return batteryLow;
        }
        switch (cfg.accentMode) {
            case WidgetConfig.ACCENT_SECONDARY:
                return secondary;
            case WidgetConfig.ACCENT_TERTIARY:
                return tertiary;
            case WidgetConfig.ACCENT_STATUS:
                if (charging || batteryPercent >= 50) return batteryGood;
                if (batteryPercent >= 21) return batteryWarn;
                return batteryLow;
            case WidgetConfig.ACCENT_PRIMARY:
            default:
                return primary;
        }
    }

    public int trackColor(WidgetConfig cfg) {
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TONAL) {
            return withAlpha(textPrimary, isDark ? 48 : 34);
        }
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT) {
            return withAlpha(textPrimary, 64);
        }
        return track;
    }

    public int contrastTextOn(int bgColor) {
        double lum = (0.299 * Color.red(bgColor)
                + 0.587 * Color.green(bgColor)
                + 0.114 * Color.blue(bgColor)) / 255.0;
        return lum > 0.58 ? Color.parseColor("#18181B") : Color.parseColor("#FAFAFA");
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((Math.max(0, Math.min(255, alpha))) << 24);
    }
}
