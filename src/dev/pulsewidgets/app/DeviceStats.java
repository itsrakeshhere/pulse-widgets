package dev.pulsewidgets.app;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;

import java.util.Locale;

/**
 * Reads local-only battery, storage, and memory statistics without any special permissions.
 */
public final class DeviceStats {

    public final int batteryPercent;
    public final boolean isCharging;
    public final boolean isFull;
    public final float batteryTempC;

    public final int storageUsedPercent;
    public final long storageUsedBytes;
    public final long storageTotalBytes;

    public final int ramUsedPercent;
    public final long ramUsedBytes;
    public final long ramTotalBytes;

    public DeviceStats(
            int batteryPercent,
            boolean isCharging,
            boolean isFull,
            float batteryTempC,
            int storageUsedPercent,
            long storageUsedBytes,
            long storageTotalBytes,
            int ramUsedPercent,
            long ramUsedBytes,
            long ramTotalBytes) {
        this.batteryPercent = batteryPercent;
        this.isCharging = isCharging;
        this.isFull = isFull;
        this.batteryTempC = batteryTempC;
        this.storageUsedPercent = storageUsedPercent;
        this.storageUsedBytes = storageUsedBytes;
        this.storageTotalBytes = storageTotalBytes;
        this.ramUsedPercent = ramUsedPercent;
        this.ramUsedBytes = ramUsedBytes;
        this.ramTotalBytes = ramTotalBytes;
    }

    public static DeviceStats read(Context ctx) {
        int pct = 0;
        boolean charging = false;
        boolean full = false;
        float tempC = 0f;

        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent intent = ctx.getApplicationContext().registerReceiver(null, filter);
        if (intent != null) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level >= 0 && scale > 0) {
                pct = Math.max(0, Math.min(100, Math.round(level * 100f / scale)));
            }
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            full = status == BatteryManager.BATTERY_STATUS_FULL;
            int tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            tempC = tempTenths / 10f;
        }

        // Storage stats
        long sTotal = 0L;
        long sUsed = 0L;
        int sPct = 0;
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            sTotal = stat.getTotalBytes();
            long sFree = stat.getAvailableBytes();
            sUsed = Math.max(0L, sTotal - sFree);
            if (sTotal > 0) {
                sPct = Math.max(0, Math.min(100, Math.round(sUsed * 100f / sTotal)));
            }
        } catch (Throwable ignored) {
        }

        // RAM stats
        long rTotal = 0L;
        long rUsed = 0L;
        int rPct = 0;
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                rTotal = mi.totalMem;
                rUsed = Math.max(0L, rTotal - mi.availMem);
                if (rTotal > 0) {
                    rPct = Math.max(0, Math.min(100, Math.round(rUsed * 100f / rTotal)));
                }
            }
        } catch (Throwable ignored) {
        }

        return new DeviceStats(pct, charging, full, tempC, sPct, sUsed, sTotal, rPct, rUsed, rTotal);
    }

    public String statusDetail() {
        String temp = batteryTempC > 0f
                ? String.format(Locale.getDefault(), "%.0f°C", batteryTempC)
                : "";
        if (isFull) {
            return temp.isEmpty() ? "Full" : "Full · " + temp;
        } else if (isCharging) {
            return temp.isEmpty() ? "Charging" : "⚡ Charging · " + temp;
        } else {
            return temp;
        }
    }

    public String shortStatus() {
        if (isFull) return "Full";
        if (isCharging) return "⚡ Charging";
        if (batteryTempC > 0f) return String.format(Locale.getDefault(), "%.0f°C", batteryTempC);
        return "";
    }

    public static String formatGb(long bytes) {
        double gb = bytes / (1024.0 * 1024.0 * 1024.0);
        if (gb >= 100.0) {
            return String.format(Locale.getDefault(), "%.0f GB", gb);
        }
        return String.format(Locale.getDefault(), "%.1f GB", gb);
    }

    public String storageShortText() {
        return storageUsedPercent + "% · " + formatGb(storageTotalBytes - storageUsedBytes) + " free";
    }

    public String ramShortText() {
        return formatGb(ramUsedBytes) + " / " + formatGb(ramTotalBytes);
    }
}
