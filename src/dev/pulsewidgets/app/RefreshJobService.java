package dev.pulsewidgets.app;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/**
 * Lightweight 15-minute periodic refresh job (zero network access, persists across reboots).
 */
public class RefreshJobService extends JobService {

    private static final int JOB_ID = 4109;
    private static final long PERIOD_MS = 15L * 60L * 1000L;

    @Override
    public boolean onStartJob(JobParameters params) {
        BaseWidgetProvider.updateAll(this);
        return false;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }

    public static void schedule(Context context) {
        JobScheduler scheduler = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (scheduler == null) return;
        if (scheduler.getPendingJob(JOB_ID) != null) return;

        ComponentName component = new ComponentName(context, RefreshJobService.class);
        JobInfo info = new JobInfo.Builder(JOB_ID, component)
                .setPeriodic(PERIOD_MS)
                .setPersisted(true)
                .setRequiresDeviceIdle(false)
                .setRequiresCharging(false)
                .build();
        try {
            scheduler.schedule(info);
        } catch (Throwable ignored) {
        }
    }
}
