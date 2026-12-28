package dev.pulsewidgets.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

/**
 * Shared AppWidgetProvider implementation for 1x1, 2x1, and 2x2 Pulse Widgets.
 */
public abstract class BaseWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "dev.pulsewidgets.app.ACTION_REFRESH";

    protected abstract int getSizeClass();

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        RefreshJobService.schedule(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        DeviceStats stats = DeviceStats.read(context);
        for (int id : appWidgetIds) {
            updateOne(context, mgr, id, getSizeClass(), stats);
        }
        RefreshJobService.schedule(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager mgr, int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, mgr, appWidgetId, newOptions);
        updateOne(context, mgr, appWidgetId, getSizeClass(), DeviceStats.read(context));
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        super.onDeleted(context, appWidgetIds);
        for (int id : appWidgetIds) {
            WidgetConfig.delete(context, id);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
            updateAll(context);
        }
    }

    public static void updateOne(Context context, AppWidgetManager mgr, int appWidgetId, int sizeClass, DeviceStats stats) {
        WidgetConfig cfg = WidgetConfig.load(context, appWidgetId, sizeClass);
        Bundle opts = mgr.getAppWidgetOptions(appWidgetId);
        RemoteViews rv = WidgetRenderer.buildRemoteViews(context, appWidgetId, cfg, stats, opts);
        mgr.updateAppWidget(appWidgetId, rv);
    }

    public static void updateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        DeviceStats stats = DeviceStats.read(context);
        Class<?>[] providers = {
                WidgetProvider1x1.class,
                WidgetProvider2x1.class,
                WidgetProvider2x2.class
        };
        int[] sizes = {
                WidgetConfig.SIZE_1X1,
                WidgetConfig.SIZE_2X1,
                WidgetConfig.SIZE_2X2
        };
        for (int i = 0; i < providers.length; i++) {
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, providers[i]));
            for (int id : ids) {
                updateOne(context, mgr, id, sizes[i], stats);
            }
        }
    }

    public static Class<? extends BaseWidgetProvider> providerClassForSize(int sizeClass) {
        if (sizeClass == WidgetConfig.SIZE_1X1) return WidgetProvider1x1.class;
        if (sizeClass == WidgetConfig.SIZE_2X1) return WidgetProvider2x1.class;
        return WidgetProvider2x2.class;
    }

    public static int sizeClassForProvider(ComponentName cn) {
        if (cn == null) return WidgetConfig.SIZE_2X1;
        String cls = cn.getClassName();
        if (cls.endsWith("WidgetProvider1x1")) return WidgetConfig.SIZE_1X1;
        if (cls.endsWith("WidgetProvider2x2")) return WidgetConfig.SIZE_2X2;
        return WidgetConfig.SIZE_2X1;
    }
}
