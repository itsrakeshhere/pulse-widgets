package dev.pulsewidgets.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Lightweight Material You UI component builders (zero external dependencies).
 */
public final class UiHelper {

    public interface OnIndexSelected {
        void onSelected(int index);
    }

    public interface OnToggleChanged {
        void onChanged(boolean checked);
    }

    private UiHelper() {
    }

    public static int dp(Context ctx, float value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    public static LinearLayout makeCard(Context ctx, int bgColor, float radiusDp) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        card.setBackground(gd);
        int p = dp(ctx, 16);
        card.setPadding(p, p, p, p);
        return card;
    }

    public static TextView makeSectionLabel(Context ctx, String text, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text.toUpperCase());
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setLetterSpacing(0.08f);
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 18);
        lp.bottomMargin = dp(ctx, 8);
        lp.leftMargin = dp(ctx, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    public static TextView makePillBadge(Context ctx, String text, int bgColor, int fgColor) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fgColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(ctx, 999));
        tv.setBackground(gd);
        tv.setPadding(dp(ctx, 12), dp(ctx, 5), dp(ctx, 12), dp(ctx, 5));
        return tv;
    }

    public static TextView makeFilledButton(Context ctx, String text, int bgColor, int fgColor, View.OnClickListener listener) {
        TextView btn = new TextView(ctx);
        btn.setText(text);
        btn.setTextColor(fgColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(dp(ctx, 999));
        RippleDrawable rd = new RippleDrawable(
                ColorStateList.valueOf(ThemePalette.withAlpha(fgColor, 48)), gd, gd);
        btn.setBackground(rd);
        btn.setPadding(dp(ctx, 20), dp(ctx, 12), dp(ctx, 20), dp(ctx, 12));
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setOnClickListener(listener);
        return btn;
    }

    public static TextView makeTonalButton(Context ctx, String text, int bgColor, int fgColor, View.OnClickListener listener) {
        TextView btn = makeFilledButton(ctx, text, bgColor, fgColor, listener);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btn.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10));
        return btn;
    }

    public static View makeChipGroup(
            Context ctx,
            String[] labels,
            int selectedIndex,
            int chipBg,
            int chipFg,
            int selectedBg,
            int selectedFg,
            OnIndexSelected listener) {
        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] chips = new TextView[labels.length];

        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView chip = new TextView(ctx);
            chip.setText(labels[i]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            chip.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(ctx, 15), dp(ctx, 9), dp(ctx, 15), dp(ctx, 9));
            styleChip(ctx, chip, i == selectedIndex, chipBg, chipFg, selectedBg, selectedFg);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                for (int j = 0; j < chips.length; j++) {
                    styleChip(ctx, chips[j], j == idx, chipBg, chipFg, selectedBg, selectedFg);
                }
                listener.onSelected(idx);
            });
            chips[i] = chip;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < labels.length - 1) lp.rightMargin = dp(ctx, 8);
            row.addView(chip, lp);
        }

        scroll.addView(row);
        return scroll;
    }

    /**
     * Equal-column grid of selectable chips (2 or more per row) so every option is visible
     * immediately without horizontal scrolling on narrow phones.
     */
    public static View makeChipGrid(
            Context ctx,
            String[] labels,
            int columns,
            int selectedIndex,
            int chipBg,
            int chipFg,
            int selectedBg,
            int selectedFg,
            OnIndexSelected listener) {
        LinearLayout container = new LinearLayout(ctx);
        container.setOrientation(LinearLayout.VERTICAL);
        TextView[] chips = new TextView[labels.length];

        int rows = (labels.length + columns - 1) / columns;
        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r < rows - 1) rlp.bottomMargin = dp(ctx, 8);
            row.setLayoutParams(rlp);

            for (int c = 0; c < columns; c++) {
                int i = r * columns + c;
                if (i >= labels.length) {
                    View spacer = new View(ctx);
                    row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                    continue;
                }
                final int idx = i;
                TextView chip = new TextView(ctx);
                chip.setText(labels[i]);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                chip.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(ctx, 10), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10));
                styleChip(ctx, chip, i == selectedIndex, chipBg, chipFg, selectedBg, selectedFg);
                chip.setClickable(true);
                chip.setFocusable(true);
                chip.setOnClickListener(v -> {
                    for (int j = 0; j < chips.length; j++) {
                        styleChip(ctx, chips[j], j == idx, chipBg, chipFg, selectedBg, selectedFg);
                    }
                    listener.onSelected(idx);
                });
                chips[i] = chip;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c < columns - 1) lp.rightMargin = dp(ctx, 8);
                row.addView(chip, lp);
            }
            container.addView(row);
        }
        return container;
    }

    private static void styleChip(
            Context ctx, TextView chip, boolean selected,
            int chipBg, int chipFg, int selectedBg, int selectedFg) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(selected ? selectedBg : chipBg);
        gd.setCornerRadius(dp(ctx, 14));
        RippleDrawable rd = new RippleDrawable(
                ColorStateList.valueOf(ThemePalette.withAlpha(selected ? selectedFg : chipFg, 36)), gd, gd);
        chip.setBackground(rd);
        chip.setTextColor(selected ? selectedFg : chipFg);
    }

    public static View makeToggleRow(
            Context ctx,
            String title,
            String subtitle,
            boolean checked,
            int titleColor,
            int subtitleColor,
            int accentColor,
            OnToggleChanged listener) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 10), 0, dp(ctx, 10));

        LinearLayout texts = new LinearLayout(ctx);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(titleColor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        texts.addView(t);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = new TextView(ctx);
            s.setText(subtitle);
            s.setTextColor(subtitleColor);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            texts.addView(s);
        }

        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(ctx);
        sw.setChecked(checked);
        ColorStateList thumbTint = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accentColor, Color.parseColor("#9E9E9E")});
        ColorStateList trackTint = new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{ThemePalette.withAlpha(accentColor, 100), ThemePalette.withAlpha(subtitleColor, 60)});
        sw.setThumbTintList(thumbTint);
        sw.setTrackTintList(trackTint);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> listener.onChanged(isChecked));
        row.addView(sw);

        row.setOnClickListener(v -> sw.toggle());
        return row;
    }

    public static View makeDivider(Context ctx, int color) {
        View v = new View(ctx);
        v.setBackgroundColor(ThemePalette.withAlpha(color, 38));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1)));
        v.setLayoutParams(lp);
        return v;
    }
}
