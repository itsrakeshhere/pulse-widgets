package dev.pulsewidgets.app;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;

/**
 * Resolves Material You system tokens AND direct Home/Lock wallpaper colors
 * via WallpaperManager.getWallpaperColors() (zero extra permissions on Android 8.1+).
 */
public final class ThemePalette {

    public static final class ResolvedAccents {
        public final int primary;
        public final int secondary;
        public final int tertiary;
        public final String statusText;
        public final boolean usedWallpaper;

        public ResolvedAccents(int primary, int secondary, int tertiary, String statusText, boolean usedWallpaper) {
            this.primary = primary;
            this.secondary = secondary;
            this.tertiary = tertiary;
            this.statusText = statusText;
            this.usedWallpaper = usedWallpaper;
        }
    }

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

    /**
     * Resolves Primary / Secondary / Tertiary accent colors from either:
     * - Direct Home Wallpaper colors (FLAG_SYSTEM)
     * - Direct Lock Screen Wallpaper colors (FLAG_LOCK, falling back to FLAG_SYSTEM if shared)
     * - Android Material You System Palette (system_accent1/2/3)
     */
    public ResolvedAccents resolveAccents(Context ctx, int colorSource) {
        if (colorSource == WidgetConfig.COLOR_SRC_SYSTEM || Build.VERSION.SDK_INT < 27) {
            return new ResolvedAccents(primary, secondary, tertiary,
                    "Using system Material You palette", false);
        }

        try {
            WallpaperManager wm = WallpaperManager.getInstance(ctx.getApplicationContext());
            WallpaperColors wc = null;
            String label;

            if (colorSource == WidgetConfig.COLOR_SRC_LOCK_WALLPAPER) {
                wc = wm.getWallpaperColors(WallpaperManager.FLAG_LOCK);
                if (wc != null) {
                    label = "Live colors extracted from Lock wallpaper";
                } else {
                    wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                    label = wc != null
                            ? "Shared wallpaper — using Home wallpaper colors"
                            : "Wallpaper colors unavailable — using System palette";
                }
            } else {
                wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                label = wc != null
                        ? "Live colors extracted from Home wallpaper"
                        : "Wallpaper colors unavailable — using System palette";
            }

            if (wc != null && wc.getPrimaryColor() != null) {
                int rawP = wc.getPrimaryColor().toArgb();
                int tunedP = tuneForContrast(rawP, isDark);

                int rawS = wc.getSecondaryColor() != null
                        ? wc.getSecondaryColor().toArgb()
                        : shiftHue(rawP, 28f);
                int tunedS = tuneForContrast(rawS, isDark);

                int rawT = wc.getTertiaryColor() != null
                        ? wc.getTertiaryColor().toArgb()
                        : shiftHue(rawP, -34f);
                int tunedT = tuneForContrast(rawT, isDark);

                return new ResolvedAccents(tunedP, tunedS, tunedT, label, true);
            }
        } catch (Throwable ignored) {
        }

        return new ResolvedAccents(primary, secondary, tertiary,
                "Wallpaper colors unavailable — using System palette", false);
    }

    public int accentColor(Context ctx, WidgetConfig cfg, int batteryPercent, boolean charging) {
        if (cfg.lowBatteryWarning && !charging && batteryPercent <= 20) {
            return batteryLow;
        }
        ResolvedAccents acc = resolveAccents(ctx, cfg.colorSource);
        switch (cfg.accentMode) {
            case WidgetConfig.ACCENT_SECONDARY:
                return acc.secondary;
            case WidgetConfig.ACCENT_TERTIARY:
                return acc.tertiary;
            case WidgetConfig.ACCENT_STATUS:
                if (charging || batteryPercent >= 50) return batteryGood;
                if (batteryPercent >= 21) return batteryWarn;
                return batteryLow;
            case WidgetConfig.ACCENT_PRIMARY:
            default:
                return acc.primary;
        }
    }

    public int trackColor(WidgetConfig cfg) {
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TONAL) {
            return withAlpha(textPrimary, isDark ? 48 : 34);
        }
        if (cfg.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT) {
            return withAlpha(textPrimary, 72);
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

    public static String toHex(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }

    /**
     * Tunes wallpaper-extracted colors so they pop cleanly on both AMOLED dark and bright light surfaces
     * without turning washed-out or unreadable.
     */
    private static int tuneForContrast(int color, boolean dark) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        if (dark) {
            // Keep rich hue/saturation on dark AMOLED instead of pale pastel washout
            if (hsv[1] > 0.10f) {
                hsv[1] = Math.max(0.38f, Math.min(0.88f, hsv[1] * 1.08f));
            }
            hsv[2] = Math.max(0.80f, Math.min(0.98f, hsv[2] < 0.72f ? 0.88f : hsv[2]));
        } else {
            // Keep crisp contrast against light surfaces
            if (hsv[1] > 0.10f) {
                hsv[1] = Math.max(0.42f, Math.min(0.92f, hsv[1] * 1.10f));
            }
            hsv[2] = Math.min(0.76f, Math.max(0.42f, hsv[2]));
        }
        return Color.HSVToColor(hsv);
    }

    private static int shiftHue(int color, float degrees) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[0] = (hsv[0] + degrees + 360f) % 360f;
        return Color.HSVToColor(hsv);
    }
}
