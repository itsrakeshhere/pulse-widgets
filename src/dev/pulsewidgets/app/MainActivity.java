package dev.pulsewidgets.app;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Companion launcher screen showing live offline device stats, all battery gauge styles,
 * one-tap "Add to Home Screen" buttons for 1x1 / 2x1 / 2x2 widgets, and active placed widgets.
 */
public class MainActivity extends Activity {

    private LinearLayout contentContainer;
    private ThemePalette pal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pal = ThemePalette.from(this);
        RefreshJobService.schedule(this);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        pal = ThemePalette.from(this);
        render();
        BaseWidgetProvider.updateAll(this);
    }

    private void render() {
        DeviceStats stats = DeviceStats.read(this);
        int windowBg = getColor(R.color.pw_window_bg);
        int cardBg = getColor(R.color.pw_card_bg);
        int chipBg = getColor(R.color.pw_chip_bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(windowBg);
        scroll.setFitsSystemWindows(true);
        scroll.setVerticalScrollBarEnabled(false);

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(UiHelper.dp(this, 18), UiHelper.dp(this, 18), UiHelper.dp(this, 18), UiHelper.dp(this, 28));

        // Header
        TextView appTitle = new TextView(this);
        appTitle.setText("Pulse Widgets");
        appTitle.setTextColor(pal.textPrimary);
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        appTitle.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        contentContainer.addView(appTitle);

        LinearLayout badges = new LinearLayout(this);
        badges.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.topMargin = UiHelper.dp(this, 6);
        badges.setLayoutParams(badgeLp);
        badges.addView(UiHelper.makePillBadge(this, "100% Offline · Zero Network", pal.primaryContainer, pal.onPrimaryContainer));
        View gap = new View(this);
        badges.addView(gap, new LinearLayout.LayoutParams(UiHelper.dp(this, 8), 1));
        badges.addView(UiHelper.makePillBadge(this, "Material You", chipBg, pal.textPrimary));
        contentContainer.addView(badges);

        // Live Device Stats card
        ThemePalette.ResolvedAccents homeAcc = pal.resolveAccents(this, WidgetConfig.COLOR_SRC_HOME_WALLPAPER);
        int liveAccent = homeAcc.primary;

        contentContainer.addView(UiHelper.makeSectionLabel(this, "Live Device Stats", pal.primary));
        LinearLayout statsCard = UiHelper.makeCard(this, cardBg, 24);
        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        statsRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView ring = new ImageView(this);
        int ringPx = UiHelper.dp(this, 68);
        ring.setImageBitmap(GaugeRenderer.renderRing(
                Math.round(68 * 3f), stats.batteryPercent, stats.isCharging, true,
                liveAccent, pal.track, pal.textPrimary, 0.13f));
        statsRow.addView(ring, new LinearLayout.LayoutParams(ringPx, ringPx));

        LinearLayout infoCol = new LinearLayout(this);
        infoCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        infoLp.leftMargin = UiHelper.dp(this, 16);
        infoCol.setLayoutParams(infoLp);

        TextView bLine = new TextView(this);
        String detail = stats.statusDetail();
        bLine.setText("Battery " + stats.batteryPercent + "%" + (detail.isEmpty() ? "" : " · " + detail));
        bLine.setTextColor(pal.textPrimary);
        bLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        bLine.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        infoCol.addView(bLine);

        TextView sLine = new TextView(this);
        sLine.setText("Storage: " + stats.storageShortText());
        sLine.setTextColor(pal.textSecondary);
        sLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sLine.setPadding(0, UiHelper.dp(this, 3), 0, 0);
        infoCol.addView(sLine);

        TextView rLine = new TextView(this);
        rLine.setText("Memory: " + stats.ramShortText());
        rLine.setTextColor(pal.textSecondary);
        rLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        rLine.setPadding(0, UiHelper.dp(this, 2), 0, 0);
        infoCol.addView(rLine);

        statsRow.addView(infoCol);
        statsCard.addView(statsRow);
        contentContainer.addView(statsCard);

        // Battery Gauge Styles Showcase
        contentContainer.addView(UiHelper.makeSectionLabel(this, "Battery Gauge Styles", pal.primary));
        LinearLayout styleCard = UiHelper.makeCard(this, cardBg, 24);
        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        styleRow.setGravity(Gravity.CENTER_VERTICAL);

        int onLive = pal.contrastTextOn(liveAccent);
        styleRow.addView(makeStyleTile("Ring", GaugeRenderer.renderRing(
                144, stats.batteryPercent, stats.isCharging, true, liveAccent, pal.track, pal.textPrimary, 0.13f), 48, 48));
        styleRow.addView(makeStyleTile("Pill ↕", GaugeRenderer.renderVerticalPill(
                84, 150, stats.batteryPercent, stats.isCharging, true, liveAccent, pal.track, onLive, pal.textPrimary), 28, 50));
        styleRow.addView(makeStyleTile("Pill ↔", GaugeRenderer.renderHorizontalPill(
                210, 60, stats.batteryPercent, stats.isCharging, true, liveAccent, pal.track, onLive, pal.textPrimary), 70, 20));
        styleRow.addView(makeStyleTile("Bars", GaugeRenderer.renderSegmentedBar(
                210, 54, stats.batteryPercent, stats.isCharging, true, liveAccent, pal.track, pal.textPrimary), 70, 18));

        styleCard.addView(styleRow);
        contentContainer.addView(styleCard);

        // Widget Sizes & Pin Buttons
        contentContainer.addView(UiHelper.makeSectionLabel(this, "Add Widget to Home Screen", pal.primary));
        contentContainer.addView(makeWidgetCard(
                "1×1 Compact",
                "Minimal tile with Ring, Vertical Pill, Horizontal Pill, Bars, or Chip.",
                WidgetConfig.SIZE_1X1, stats, cardBg));
        contentContainer.addView(makeWidgetCard(
                "2×1 Bar",
                "Sleek clock, date, and battery bar with optional storage or RAM.",
                WidgetConfig.SIZE_2X1, stats, cardBg));
        contentContainer.addView(makeWidgetCard(
                "2×2 Card",
                "Resizable bento card combining clock, date, battery, storage, and RAM.",
                WidgetConfig.SIZE_2X2, stats, cardBg));

        // Active Widgets List
        List<int[]> active = findActiveWidgets();
        contentContainer.addView(UiHelper.makeSectionLabel(this, "Active Widgets (" + active.size() + ")", pal.primary));
        if (active.isEmpty()) {
            LinearLayout empty = UiHelper.makeCard(this, cardBg, 22);
            TextView et = new TextView(this);
            et.setText("No widgets placed yet. Tap \"Add to Home Screen\" above or add Pulse Widgets from your launcher's widget picker.\n\nSupports home screen and keyguard/lock screen hosts on compatible Android versions.");
            et.setTextColor(pal.textSecondary);
            et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            et.setLineSpacing(0, 1.25f);
            empty.addView(et);
            contentContainer.addView(empty);
        } else {
            for (int[] entry : active) {
                final int id = entry[0];
                final int sz = entry[1];
                WidgetConfig cfg = WidgetConfig.load(this, id, sz);
                LinearLayout item = UiHelper.makeCard(this, cardBg, 20);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ilp.bottomMargin = UiHelper.dp(this, 8);
                item.setLayoutParams(ilp);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);

                LinearLayout tc = new LinearLayout(this);
                tc.setOrientation(LinearLayout.VERTICAL);
                TextView t1 = new TextView(this);
                t1.setText(WidgetConfig.sizeName(cfg.sizeClass) + "  #" + id);
                t1.setTextColor(pal.textPrimary);
                t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                t1.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                tc.addView(t1);

                TextView t2 = new TextView(this);
                t2.setText(cfg.summaryItems());
                t2.setTextColor(pal.textSecondary);
                t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                tc.addView(t2);
                row.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                row.addView(UiHelper.makeTonalButton(this, "Customize",
                        pal.primaryContainer, pal.onPrimaryContainer, v -> {
                            Intent i = new Intent(this, ConfigActivity.class);
                            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
                            i.putExtra(ConfigActivity.EXTRA_SIZE_CLASS, sz);
                            startActivity(i);
                        }));
                item.addView(row);

                LinearLayout quickRow = new LinearLayout(this);
                quickRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                qrLp.topMargin = UiHelper.dp(this, 8);
                quickRow.setLayoutParams(qrLp);

                boolean isTransp = cfg.surfaceStyle == WidgetConfig.SURFACE_TRANSPARENT;
                TextView tBtn = UiHelper.makeTonalButton(
                        this,
                        isTransp ? "✓ Transparent BG" : "Make Transparent",
                        isTransp ? pal.primary : chipBg,
                        isTransp ? pal.onPrimary : pal.textPrimary,
                        v -> {
                            cfg.surfaceStyle = isTransp
                                    ? WidgetConfig.SURFACE_DYNAMIC
                                    : WidgetConfig.SURFACE_TRANSPARENT;
                            WidgetConfig.save(this, id, cfg);
                            BaseWidgetProvider.updateOne(this, AppWidgetManager.getInstance(this), id, sz, DeviceStats.read(this));
                            render();
                        });
                quickRow.addView(tBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                View qGap = new View(this);
                quickRow.addView(qGap, new LinearLayout.LayoutParams(UiHelper.dp(this, 8), 1));

                TextView rBtn = UiHelper.makeTonalButton(
                        this,
                        "◎ Ring Only",
                        chipBg,
                        pal.textPrimary,
                        v -> {
                            cfg.showTime = false;
                            cfg.showDate = false;
                            cfg.showDayOfWeek = false;
                            cfg.showBattery = true;
                            cfg.showBatteryPercent = true;
                            cfg.showTempOrCharging = false;
                            cfg.showStorage = false;
                            cfg.showRam = false;
                            cfg.batteryStyle = WidgetConfig.BATTERY_RING;
                            cfg.surfaceStyle = WidgetConfig.SURFACE_TRANSPARENT;
                            WidgetConfig.save(this, id, cfg);
                            BaseWidgetProvider.updateOne(this, AppWidgetManager.getInstance(this), id, sz, DeviceStats.read(this));
                            render();
                        });
                quickRow.addView(rBtn, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                item.addView(quickRow);
                contentContainer.addView(item);
            }
        }

        // Lock screen & privacy note
        TextView note = new TextView(this);
        note.setText("Privacy & Lock Screen Note\n• Uses zero network, location, or storage permissions.\n• Uses Android 12+ Material You dynamic wallpaper colors automatically.\n• Declared with home_screen|keyguard support for compatible Android tablets and lock screen widget hosts.");
        note.setTextColor(pal.textSecondary);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        note.setLineSpacing(0, 1.3f);
        note.setPadding(UiHelper.dp(this, 6), UiHelper.dp(this, 16), UiHelper.dp(this, 6), UiHelper.dp(this, 8));
        contentContainer.addView(note);

        scroll.addView(contentContainer);
        setContentView(scroll);
    }

    private View makeStyleTile(String label, android.graphics.Bitmap bmp, int wDp, int hDp) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout box = new FrameLayout(this);
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams ivLp = new FrameLayout.LayoutParams(UiHelper.dp(this, wDp), UiHelper.dp(this, hDp));
        ivLp.gravity = Gravity.CENTER;
        box.addView(iv, ivLp);
        col.addView(box, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 56)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(pal.textSecondary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tv.setPadding(0, UiHelper.dp(this, 4), 0, 0);
        col.addView(tv);
        return col;
    }

    private View makeWidgetCard(String title, String desc, int sizeClass, DeviceStats stats, int cardBg) {
        LinearLayout card = UiHelper.makeCard(this, cardBg, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = UiHelper.dp(this, 12);
        card.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(pal.textPrimary);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        card.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextColor(pal.textSecondary);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        d.setPadding(0, UiHelper.dp(this, 2), 0, UiHelper.dp(this, 12));
        card.addView(d);

        FrameLayout stage = new FrameLayout(this);
        int stageBg = pal.isDark ? 0x33FFFFFF : 0x10000000;
        android.graphics.drawable.GradientDrawable sgd = new android.graphics.drawable.GradientDrawable();
        sgd.setColor(stageBg);
        sgd.setCornerRadius(UiHelper.dp(this, 18));
        stage.setBackground(sgd);
        stage.setPadding(UiHelper.dp(this, 8), UiHelper.dp(this, 12), UiHelper.dp(this, 8), UiHelper.dp(this, 12));
        stage.addView(WidgetRenderer.buildPreviewView(this, WidgetConfig.defaultForSize(sizeClass), stats, pal.isDark));
        card.addView(stage);

        TextView addBtn = UiHelper.makeFilledButton(this, "Add to Home Screen",
                pal.primary, pal.onPrimary, v -> requestPin(sizeClass));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = UiHelper.dp(this, 12);
        card.addView(addBtn, blp);

        return card;
    }

    private void requestPin(int sizeClass) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, BaseWidgetProvider.providerClassForSize(sizeClass));
        if (mgr.isRequestPinAppWidgetSupported()) {
            boolean ok = mgr.requestPinAppWidget(provider, null, null);
            if (ok) {
                Toast.makeText(this, "Confirm placement on your home screen!", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        Toast.makeText(this, "Long-press your home screen → Widgets → Pulse Widgets", Toast.LENGTH_LONG).show();
    }

    private List<int[]> findActiveWidgets() {
        List<int[]> result = new ArrayList<>();
        AppWidgetManager mgr = AppWidgetManager.getInstance(this);
        int[] sizes = {WidgetConfig.SIZE_1X1, WidgetConfig.SIZE_2X1, WidgetConfig.SIZE_2X2};
        Class<?>[] providers = {WidgetProvider1x1.class, WidgetProvider2x1.class, WidgetProvider2x2.class};
        for (int i = 0; i < providers.length; i++) {
            int[] ids = mgr.getAppWidgetIds(new ComponentName(this, providers[i]));
            for (int id : ids) {
                result.add(new int[]{id, sizes[i]});
            }
        }
        return result;
    }
}
