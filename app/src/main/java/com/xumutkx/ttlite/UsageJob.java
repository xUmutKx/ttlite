package com.xumutkx.ttlite;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class UsageJob extends JobService {
    @Override public boolean onStartJob(final JobParameters p) {
        new Thread(new Runnable() {
            @Override public void run() {
                try { Checker.run(getApplicationContext()); } finally { jobFinished(p, false); }
            }
        }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }
}
