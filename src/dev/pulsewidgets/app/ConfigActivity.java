package dev.pulsewidgets.app;

import android.app.Activity;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Per-widget Material You customization screen with live preview (light & dark toggle),
 * item toggles (time, date, day, battery, %, temp/charging, storage, RAM), battery gauge styles
 * (ring, horizontal pill, vertical pill, segmented bars, chip), surface/corner/accent options, and tap action.
 */
public class ConfigActivity extends Activity {

    public static final String EXTRA_SIZE_CLASS = "extra_size_class";

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private WidgetConfig config;
    private DeviceStats stats;
    private boolean previewDark;
    private FrameLayout previewStage;
    private ThemePalette pal;
    private TextView colorStatusText;
    private LinearLayout swatchRow;
    private Object wallpaperListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setResult(RESULT_CANCELED);

        pal = ThemePalette.from(this);
        previewDark = pal.isDark;
        stats = DeviceStats.read(this);

        Intent intent = getIntent();
        if (intent != null && intent.getExtras() != null) {
            appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        int fallbackSize = intent.getIntExtra(EXTRA_SIZE_CLASS, WidgetConfig.SIZE_2X1);
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        AppWidgetProviderInfo info = mgr.getAppWidgetInfo(appWidgetId);
        if (info != null && info.provider != null) {
            fallbackSize = BaseWidgetProvider.sizeClassForProvider(info.provider);
        }

        config = WidgetConfig.load(this, appWidgetId, fallbackSize);
        buildUi();
    }

    private void buildUi() {
        int windowBg = getColor(R.color.pw_window_bg);
        int cardBg = getColor(R.color.pw_card_bg);
        int chipBg = getColor(R.color.pw_chip_bg);
        int selectedBg = getColor(R.color.pw_chip_selected_bg);
        int selectedFg = getColor(R.color.pw_chip_selected_fg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(windowBg);
        root.setFitsSystemWindows(true);

        // Top app bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(UiHelper.dp(this, 18), UiHelper.dp(this, 14), UiHelper.dp(this, 18), UiHelper.dp(this, 10));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Customize Widget");
        title.setTextColor(pal.textPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        title.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        titleCol.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(WidgetConfig.sizeName(config.sizeClass) + " · Adapts to wallpaper");
        subtitle.setTextColor(pal.textSecondary);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        titleCol.addView(subtitle);
        bar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView themeBtn = UiHelper.makeTonalButton(
                this, previewDark ? "☾ Dark" : "☀ Light",
                chipBg, pal.textPrimary, v -> {
                    previewDark = !previewDark;
                    ((TextView) v).setText(previewDark ? "☾ Dark" : "☀ Light");
                    refreshPreview();
                    refreshSwatches();
                });
        bar.addView(themeBtn);
        root.addView(bar);

        // Live preview stage
        previewStage = new FrameLayout(this);
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                UiHelper.dp(this, config.sizeClass == WidgetConfig.SIZE_2X2 ? 212 : 136));
        stageLp.leftMargin = UiHelper.dp(this, 16);
        stageLp.rightMargin = UiHelper.dp(this, 16);
        stageLp.bottomMargin = UiHelper.dp(this, 6);
        previewStage.setLayoutParams(stageLp);
        root.addView(previewStage);
        refreshPreview();

        // Quick preset bar
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prLp.leftMargin = UiHelper.dp(this, 16);
        prLp.rightMargin = UiHelper.dp(this, 16);
        prLp.bottomMargin = UiHelper.dp(this, 6);
        presetRow.setLayoutParams(prLp);

        TextView ringOnlyBtn = UiHelper.makeTonalButton(this, "◎ Ring Only (Transparent)",
                pal.primaryContainer, pal.onPrimaryContainer, v -> {
                    config.showTime = false;
                    config.showDate = false;
                    config.showDayOfWeek = false;
                    config.showBattery = true;
                    config.showBatteryPercent = true;
                    config.showTempOrCharging = false;
                    config.showStorage = false;
                    config.showRam = false;
                    config.batteryStyle = WidgetConfig.BATTERY_RING;
                    config.surfaceStyle = WidgetConfig.SURFACE_TRANSPARENT;
                    buildUi();
                });
        presetRow.addView(ringOnlyBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View pSpacer = new View(this);
        presetRow.addView(pSpacer, new LinearLayout.LayoutParams(UiHelper.dp(this, 8), 1));

        boolean isTranspNow = config.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT;
        TextView transpBtn = UiHelper.makeTonalButton(
                this, isTranspNow ? "✓ No Background" : "Transparent BG",
                isTranspNow ? selectedBg : chipBg,
                isTranspNow ? selectedFg : pal.textPrimary,
                v -> {
                    config.surfaceStyle = (config.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT)
                            ? WidgetConfig.SURFACE_DYNAMIC
                            : WidgetConfig.SURFACE_TRANSPARENT;
                    buildUi();
                });
        presetRow.addView(transpBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(presetRow);

        // Scrollable customization panel
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 4), UiHelper.dp(this, 16), UiHelper.dp(this, 24));

        // 1. Background / Surface Style (first so users immediately find Transparent!)
        content.addView(UiHelper.makeSectionLabel(this, "Background / Surface Style", pal.primary));
        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"Dynamic", "Tonal", "Frosted Glass", "Transparent"},
                2,
                config.surfaceStyle,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> {
                    config.surfaceStyle = idx;
                    buildUi();
                }));

        // 2. Color Source (Home Wallpaper / Lock Wallpaper / System Material You)
        content.addView(UiHelper.makeSectionLabel(this, "Wallpaper Color Source", pal.primary));
        // Map chip index [0=Home, 1=Lock, 2=System] <-> WidgetConfig constants
        int srcChipIdx = config.colorSource == WidgetConfig.COLOR_SRC_HOME_WALLPAPER ? 0
                : (config.colorSource == WidgetConfig.COLOR_SRC_LOCK_WALLPAPER ? 1 : 2);
        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"Home Wallpaper", "Lock Wallpaper", "System Palette"},
                3,
                srcChipIdx,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> {
                    config.colorSource = idx == 0 ? WidgetConfig.COLOR_SRC_HOME_WALLPAPER
                            : (idx == 1 ? WidgetConfig.COLOR_SRC_LOCK_WALLPAPER : WidgetConfig.COLOR_SRC_SYSTEM);
                    refreshPreview();
                    refreshSwatches();
                }));

        colorStatusText = new TextView(this);
        colorStatusText.setTextColor(pal.textSecondary);
        colorStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        colorStatusText.setPadding(UiHelper.dp(this, 6), UiHelper.dp(this, 5), UiHelper.dp(this, 6), 0);
        content.addView(colorStatusText);

        // 3. Gauge Accent Color + live color swatches + Low Battery Tint right underneath
        content.addView(UiHelper.makeSectionLabel(this, "Gauge Accent Color", pal.primary));
        swatchRow = new LinearLayout(this);
        swatchRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.bottomMargin = UiHelper.dp(this, 8);
        swatchRow.setLayoutParams(swLp);
        content.addView(swatchRow);
        refreshSwatches();

        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"Primary", "Secondary", "Tertiary", "Battery Health"},
                2,
                config.accentMode,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> {
                    config.accentMode = idx;
                    refreshPreview();
                }));

        LinearLayout lowBattCard = UiHelper.makeCard(this, cardBg, 20);
        LinearLayout.LayoutParams lbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lbLp.topMargin = UiHelper.dp(this, 8);
        lowBattCard.setLayoutParams(lbLp);
        lowBattCard.addView(UiHelper.makeToggleRow(this, "Low Battery Tint", "Overrides accent with red at ≤ 20% (when not charging)",
                config.lowBatteryWarning, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.lowBatteryWarning = v;
                    refreshPreview();
                }));
        content.addView(lowBattCard);

        // 4. Battery Style
        content.addView(UiHelper.makeSectionLabel(this, "Battery Indicator Style", pal.primary));
        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"Ring", "Pill ↔", "Pill ↕", "Bars", "Chip"},
                3,
                config.batteryStyle,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> {
                    config.batteryStyle = idx;
                    if (!config.showBattery) config.showBattery = true;
                    refreshPreview();
                }));

        // 5. Visible Items
        content.addView(UiHelper.makeSectionLabel(this, "Visible Items", pal.primary));
        LinearLayout itemsCard = UiHelper.makeCard(this, cardBg, 22);
        itemsCard.addView(UiHelper.makeToggleRow(this, "Time", "Live clock (zero battery drain)",
                config.showTime, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showTime = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Date", "Month and day",
                config.showDate, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showDate = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Day of Week", "Show Mon / Tue alongside date",
                config.showDayOfWeek, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showDayOfWeek = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Battery Gauge", "Ring, pill, segmented bars, or chip",
                config.showBattery, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showBattery = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Battery Percentage", "Display % number on gauge",
                config.showBatteryPercent, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showBatteryPercent = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Charging & Temperature", "Shows charging badge or °C",
                config.showTempOrCharging, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showTempOrCharging = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Storage Usage", "Device internal storage used %",
                config.showStorage, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showStorage = v;
                    refreshPreview();
                }));
        itemsCard.addView(UiHelper.makeDivider(this, pal.textSecondary));
        itemsCard.addView(UiHelper.makeToggleRow(this, "Memory (RAM)", "Live system memory used %",
                config.showRam, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showRam = v;
                    refreshPreview();
                }));
        content.addView(itemsCard);

        // 6. Corner Shape
        content.addView(UiHelper.makeSectionLabel(this, "Corner Shape", pal.primary));
        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"Pill", "Rounded", "Soft"},
                3,
                config.cornerStyle,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> {
                    config.cornerStyle = idx;
                    refreshPreview();
                }));

        // 7. Clock options
        content.addView(UiHelper.makeSectionLabel(this, "Clock Format", pal.primary));
        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"System", "12-Hour", "24-Hour"},
                3,
                config.clockFormat,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> {
                    config.clockFormat = idx;
                    refreshPreview();
                }));

        LinearLayout extraCard = UiHelper.makeCard(this, cardBg, 22);
        LinearLayout.LayoutParams extraLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        extraLp.topMargin = UiHelper.dp(this, 10);
        extraCard.setLayoutParams(extraLp);
        extraCard.addView(UiHelper.makeToggleRow(this, "Show AM / PM", "Displayed in 12-hour mode",
                config.showAmPm, pal.textPrimary, pal.textSecondary, pal.primary, v -> {
                    config.showAmPm = v;
                    refreshPreview();
                }));
        content.addView(extraCard);

        // 8. Tap action
        content.addView(UiHelper.makeSectionLabel(this, "On Widget Tap", pal.primary));
        content.addView(UiHelper.makeChipGrid(
                this,
                new String[]{"Edit Widget", "Refresh", "Clock / Alarms", "Battery Info"},
                2,
                config.tapAction,
                chipBg, pal.textPrimary, selectedBg, selectedFg,
                idx -> config.tapAction = idx));

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Sticky bottom save bar
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(windowBg);
        bottomBar.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 10), UiHelper.dp(this, 16), UiHelper.dp(this, 16));

        TextView cancelBtn = UiHelper.makeTonalButton(this, "Cancel", chipBg, pal.textPrimary, v -> finish());
        bottomBar.addView(cancelBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View spacer = new View(this);
        bottomBar.addView(spacer, new LinearLayout.LayoutParams(UiHelper.dp(this, 10), 1));

        TextView applyBtn = UiHelper.makeFilledButton(this, "Apply Widget",
                getColor(R.color.pw_primary), getColor(R.color.pw_on_primary), v -> saveAndFinish());
        bottomBar.addView(applyBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(bottomBar);
        setContentView(root);
    }

    private void refreshPreview() {
        previewStage.removeAllViews();
        // Simulated wallpaper backdrop matching chosen Light/Dark mode
        int[] colors = previewDark
                ? new int[]{Color.parseColor("#1B1E2E"), Color.parseColor("#2B243B"), Color.parseColor("#1C2E35")}
                : new int[]{Color.parseColor("#DCE6F8"), Color.parseColor("#EAE0F5"), Color.parseColor("#D9EFEA")};
        GradientDrawable backdrop = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        backdrop.setCornerRadius(UiHelper.dp(this, 26));
        previewStage.setBackground(backdrop);

        View preview = WidgetRenderer.buildPreviewView(this, config, stats, previewDark);
        previewStage.addView(preview);

        if (config.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT) {
            TextView hint = new TextView(this);
            hint.setText("Transparent — outline shown in preview only");
            hint.setTextColor(previewDark ? 0xBBFFFFFF : 0x99000000);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            hlp.bottomMargin = UiHelper.dp(this, 6);
            previewStage.addView(hint, hlp);
        }
    }

    private void refreshSwatches() {
        if (swatchRow == null || colorStatusText == null) return;
        ThemePalette previewPal = ThemePalette.forNightMode(this, previewDark);
        ThemePalette.ResolvedAccents acc = previewPal.resolveAccents(this, config.colorSource);

        colorStatusText.setText(acc.statusText + (config.lowBatteryWarning && !stats.isCharging && stats.batteryPercent <= 20
                ? " · Red warning active (≤20%)" : ""));

        swatchRow.removeAllViews();
        swatchRow.addView(makeSwatch("Primary", acc.primary, previewPal.isDark));
        swatchRow.addView(makeSwatch("Secondary", acc.secondary, previewPal.isDark));
        swatchRow.addView(makeSwatch("Tertiary", acc.tertiary, previewPal.isDark));
    }

    private View makeSwatch(String label, int color, boolean darkMode) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = UiHelper.dp(this, 6);
        box.setLayoutParams(lp);
        box.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 6), UiHelper.dp(this, 8), UiHelper.dp(this, 6));

        GradientDrawable card = new GradientDrawable();
        card.setColor(getColor(R.color.pw_card_bg));
        card.setCornerRadius(UiHelper.dp(this, 12));
        box.setBackground(card);

        View dot = new View(this);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(color);
        dg.setStroke(Math.max(1, UiHelper.dp(this, 1)), darkMode ? 0x55FFFFFF : 0x22000000);
        dot.setBackground(dg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(UiHelper.dp(this, 18), UiHelper.dp(this, 18));
        dotLp.rightMargin = UiHelper.dp(this, 6);
        box.addView(dot, dotLp);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(this);
        name.setText(label);
        name.setTextColor(pal.textPrimary);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        name.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        texts.addView(name);

        TextView hex = new TextView(this);
        hex.setText(ThemePalette.toHex(color));
        hex.setTextColor(pal.textSecondary);
        hex.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        texts.addView(hex);
        box.addView(texts);
        return box;
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (Build.VERSION.SDK_INT >= 27) {
            try {
                WallpaperManager wm = WallpaperManager.getInstance(getApplicationContext());
                WallpaperManager.OnColorsChangedListener listener = (WallpaperColors colors, int which) -> {
                    refreshPreview();
                    refreshSwatches();
                };
                wm.addOnColorsChangedListener(listener, new Handler(Looper.getMainLooper()));
                wallpaperListener = listener;
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (Build.VERSION.SDK_INT >= 27 && wallpaperListener != null) {
            try {
                WallpaperManager wm = WallpaperManager.getInstance(getApplicationContext());
                wm.removeOnColorsChangedListener((WallpaperManager.OnColorsChangedListener) wallpaperListener);
            } catch (Throwable ignored) {
            }
            wallpaperListener = null;
        }
    }

    private void saveAndFinish() {
        if (!config.showTime && !config.showDate && !config.showBattery && !config.showStorage && !config.showRam) {
            Toast.makeText(this, "Enable at least one item to display.", Toast.LENGTH_SHORT).show();
            return;
        }
        WidgetConfig.save(this, appWidgetId, config);
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        BaseWidgetProvider.updateOne(this, mgr, appWidgetId, config.sizeClass, DeviceStats.read(this));
        RefreshJobService.schedule(this);

        Intent result = new Intent();
        result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        setResult(RESULT_OK, result);
        finish();
    }
}
