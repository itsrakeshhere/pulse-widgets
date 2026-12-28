package dev.pulsewidgets.app;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persisted configuration for an individual home screen widget instance.
 * Every widget ID has its own independent settings stored locally in SharedPreferences.
 */
public final class WidgetConfig {

    public static final int SIZE_1X1 = 0;
    public static final int SIZE_2X1 = 1;
    public static final int SIZE_2X2 = 2;

    public static final int BATTERY_RING = 0;
    public static final int BATTERY_PILL_H = 1;
    public static final int BATTERY_PILL_V = 2;
    public static final int BATTERY_SEGMENTED = 3;
    public static final int BATTERY_CHIP = 4;

    public static final int SURFACE_DYNAMIC = 0;
    public static final int SURFACE_TONAL = 1;
    public static final int SURFACE_GLASS = 2;
    public static final int SURFACE_TRANSPARENT = 3;

    public static final int CORNER_PILL = 0;
    public static final int CORNER_ROUNDED = 1;
    public static final int CORNER_SOFT = 2;

    public static final int ACCENT_PRIMARY = 0;
    public static final int ACCENT_SECONDARY = 1;
    public static final int ACCENT_TERTIARY = 2;
    public static final int ACCENT_STATUS = 3;

    public static final int CLOCK_SYSTEM = 0;
    public static final int CLOCK_12H = 1;
    public static final int CLOCK_24H = 2;

    public static final int TAP_SETTINGS = 0;
    public static final int TAP_REFRESH = 1;
    public static final int TAP_CLOCK = 2;
    public static final int TAP_BATTERY = 3;

    public static final int COLOR_SRC_SYSTEM = 0;
    public static final int COLOR_SRC_HOME_WALLPAPER = 1;
    public static final int COLOR_SRC_LOCK_WALLPAPER = 2;

    private static final String PREFS_NAME = "pulse_widget_configs";

    public int sizeClass;
    public boolean showTime;
    public boolean showDate;
    public boolean showDayOfWeek;
    public boolean showBattery;
    public boolean showBatteryPercent;
    public boolean showTempOrCharging;
    public boolean showStorage;
    public boolean showRam;
    public int batteryStyle;
    public int surfaceStyle;
    public int cornerStyle;
    public int accentMode;
    public int colorSource;
    public boolean lowBatteryWarning;
    public int clockFormat;
    public boolean showAmPm;
    public int tapAction;

    public WidgetConfig() {
    }

    public static WidgetConfig defaultForSize(int sizeClass) {
        WidgetConfig c = new WidgetConfig();
        c.sizeClass = sizeClass;
        c.clockFormat = CLOCK_SYSTEM;
        c.showAmPm = false;
        c.surfaceStyle = SURFACE_DYNAMIC;
        c.cornerStyle = sizeClass == SIZE_2X1 ? CORNER_ROUNDED : CORNER_ROUNDED;
        c.accentMode = ACCENT_PRIMARY;
        c.colorSource = COLOR_SRC_HOME_WALLPAPER;
        c.lowBatteryWarning = true;
        c.tapAction = TAP_SETTINGS;

        if (sizeClass == SIZE_1X1) {
            c.showTime = true;
            c.showDate = false;
            c.showDayOfWeek = false;
            c.showBattery = true;
            c.showBatteryPercent = true;
            c.showTempOrCharging = false;
            c.showStorage = false;
            c.showRam = false;
            c.batteryStyle = BATTERY_RING;
        } else if (sizeClass == SIZE_2X1) {
            c.showTime = true;
            c.showDate = true;
            c.showDayOfWeek = true;
            c.showBattery = true;
            c.showBatteryPercent = true;
            c.showTempOrCharging = false;
            c.showStorage = false;
            c.showRam = false;
            c.batteryStyle = BATTERY_RING;
        } else {
            c.showTime = true;
            c.showDate = true;
            c.showDayOfWeek = true;
            c.showBattery = true;
            c.showBatteryPercent = true;
            c.showTempOrCharging = true;
            c.showStorage = true;
            c.showRam = true;
            c.batteryStyle = BATTERY_RING;
        }
        return c;
    }

    public WidgetConfig copy() {
        WidgetConfig c = new WidgetConfig();
        c.sizeClass = sizeClass;
        c.showTime = showTime;
        c.showDate = showDate;
        c.showDayOfWeek = showDayOfWeek;
        c.showBattery = showBattery;
        c.showBatteryPercent = showBatteryPercent;
        c.showTempOrCharging = showTempOrCharging;
        c.showStorage = showStorage;
        c.showRam = showRam;
        c.batteryStyle = batteryStyle;
        c.surfaceStyle = surfaceStyle;
        c.cornerStyle = cornerStyle;
        c.accentMode = accentMode;
        c.colorSource = colorSource;
        c.lowBatteryWarning = lowBatteryWarning;
        c.clockFormat = clockFormat;
        c.showAmPm = showAmPm;
        c.tapAction = tapAction;
        return c;
    }

    public static WidgetConfig load(Context ctx, int appWidgetId, int fallbackSizeClass) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String p = key(appWidgetId);
        if (!prefs.contains(p + "exists")) {
            return defaultForSize(fallbackSizeClass);
        }
        int sz = prefs.getInt(p + "sizeClass", fallbackSizeClass);
        WidgetConfig d = defaultForSize(sz);
        WidgetConfig c = new WidgetConfig();
        c.sizeClass = sz;
        c.showTime = prefs.getBoolean(p + "showTime", d.showTime);
        c.showDate = prefs.getBoolean(p + "showDate", d.showDate);
        c.showDayOfWeek = prefs.getBoolean(p + "showDayOfWeek", d.showDayOfWeek);
        c.showBattery = prefs.getBoolean(p + "showBattery", d.showBattery);
        c.showBatteryPercent = prefs.getBoolean(p + "showBatteryPercent", d.showBatteryPercent);
        c.showTempOrCharging = prefs.getBoolean(p + "showTempOrCharging", d.showTempOrCharging);
        c.showStorage = prefs.getBoolean(p + "showStorage", d.showStorage);
        c.showRam = prefs.getBoolean(p + "showRam", d.showRam);
        c.batteryStyle = prefs.getInt(p + "batteryStyle", d.batteryStyle);
        c.surfaceStyle = prefs.getInt(p + "surfaceStyle", d.surfaceStyle);
        c.cornerStyle = prefs.getInt(p + "cornerStyle", d.cornerStyle);
        c.accentMode = prefs.getInt(p + "accentMode", d.accentMode);
        c.colorSource = prefs.getInt(p + "colorSource", d.colorSource);
        c.lowBatteryWarning = prefs.getBoolean(p + "lowBatteryWarning", d.lowBatteryWarning);
        c.clockFormat = prefs.getInt(p + "clockFormat", d.clockFormat);
        c.showAmPm = prefs.getBoolean(p + "showAmPm", d.showAmPm);
        c.tapAction = prefs.getInt(p + "tapAction", d.tapAction);
        return c;
    }

    public static void save(Context ctx, int appWidgetId, WidgetConfig c) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String p = key(appWidgetId);
        prefs.edit()
                .putBoolean(p + "exists", true)
                .putInt(p + "sizeClass", c.sizeClass)
                .putBoolean(p + "showTime", c.showTime)
                .putBoolean(p + "showDate", c.showDate)
                .putBoolean(p + "showDayOfWeek", c.showDayOfWeek)
                .putBoolean(p + "showBattery", c.showBattery)
                .putBoolean(p + "showBatteryPercent", c.showBatteryPercent)
                .putBoolean(p + "showTempOrCharging", c.showTempOrCharging)
                .putBoolean(p + "showStorage", c.showStorage)
                .putBoolean(p + "showRam", c.showRam)
                .putInt(p + "batteryStyle", c.batteryStyle)
                .putInt(p + "surfaceStyle", c.surfaceStyle)
                .putInt(p + "cornerStyle", c.cornerStyle)
                .putInt(p + "accentMode", c.accentMode)
                .putInt(p + "colorSource", c.colorSource)
                .putBoolean(p + "lowBatteryWarning", c.lowBatteryWarning)
                .putInt(p + "clockFormat", c.clockFormat)
                .putBoolean(p + "showAmPm", c.showAmPm)
                .putInt(p + "tapAction", c.tapAction)
                .apply();
    }

    public static void delete(Context ctx, int appWidgetId) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String p = key(appWidgetId);
        SharedPreferences.Editor ed = prefs.edit();
        String[] fields = {
                "exists", "sizeClass", "showTime", "showDate", "showDayOfWeek",
                "showBattery", "showBatteryPercent", "showTempOrCharging",
                "showStorage", "showRam", "batteryStyle", "surfaceStyle",
                "cornerStyle", "accentMode", "colorSource", "lowBatteryWarning",
                "clockFormat", "showAmPm", "tapAction"
        };
        for (String f : fields) {
            ed.remove(p + f);
        }
        ed.apply();
    }

    public String summaryItems() {
        StringBuilder sb = new StringBuilder();
        if (showTime) append(sb, "Time");
        if (showDate) append(sb, "Date");
        if (showBattery) append(sb, batteryStyleName(batteryStyle));
        if (showStorage) append(sb, "Storage");
        if (showRam) append(sb, "RAM");
        if (sb.length() == 0) return "Empty";
        return sb.toString();
    }

    public static String batteryStyleName(int style) {
        switch (style) {
            case BATTERY_RING: return "Ring";
            case BATTERY_PILL_H: return "Pill ↔";
            case BATTERY_PILL_V: return "Pill ↕";
            case BATTERY_SEGMENTED: return "Bars";
            case BATTERY_CHIP: return "Chip";
            default: return "Ring";
        }
    }

    public static String sizeName(int sizeClass) {
        switch (sizeClass) {
            case SIZE_1X1: return "1×1 Compact";
            case SIZE_2X1: return "2×1 Bar";
            case SIZE_2X2: return "2×2 Card";
            default: return "Widget";
        }
    }

    private static void append(StringBuilder sb, String part) {
        if (sb.length() > 0) sb.append(" · ");
        sb.append(part);
    }

    private static String key(int id) {
        return "w_" + id + "_";
    }
}
