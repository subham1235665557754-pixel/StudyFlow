package com.studyfalcon.store;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

// Har ~15 min mein Firebase check karke naye announcement ka notification dikhata hai
public class NotifyJob extends JobService {

    static final int JOB_ID = 1001;

    @Override
    public boolean onStartJob(final JobParameters params) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    Notifier.check(getApplicationContext());
                } catch (Exception e) {
                    // ignore
                }
                jobFinished(params, false);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }

    public static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            for (JobInfo j : js.getAllPendingJobs()) {
                if (j.getId() == JOB_ID) return;
            }
            JobInfo.Builder b = new JobInfo.Builder(JOB_ID, new ComponentName(c, NotifyJob.class));
            b.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
            b.setPersisted(true);
            b.setPeriodic(15 * 60 * 1000L);
            js.schedule(b.build());
        } catch (Exception e) {
            // ignore
        }
    }
}
