package dev.pulsewidgets.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Keeps widgets fresh on power state changes, reboot, package update, date/time, and locale changes.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        BaseWidgetProvider.updateAll(context);
        RefreshJobService.schedule(context);
    }
}
