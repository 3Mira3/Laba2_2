package ua.cn.stu.randomgallery.app.sync;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;
import ua.cn.stu.randomgallery.app.App;
import ua.cn.stu.randomgallery.client.RandomGalleryClient;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class SyncService extends JobService {
    private static final String TAG = SyncService.class.getSimpleName();
    private static final int JOB_ID = 1;

    private ExecutorService executorService = Executors.newSingleThreadExecutor();
    private Future<?> future;
    private SyncState syncState;

    @Override
    public boolean onStartJob(JobParameters params) {
        App app = (App) getApplicationContext();
        syncState = app.getSyncState();

        future = executorService.submit(() -> {
            RandomGalleryClient client = app.getGalleryClient();
            boolean success = false;
            try {
                success = client.syncGallery(percentage -> {
                    syncState.setProgressPercentage(percentage);
                    syncState.notifyListeners();
                });
            } catch (Exception e) {
                Log.e(TAG, "Error", e);
            }

            if (success) {
                finish(true);
            } else {
                finish(false);
            }
            jobFinished(params, !success);
        });

        syncState.setInProgress(true);
        syncState.notifyListeners();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        future.cancel(true);
        finish(false);
        return false;
    }

    private void finish(boolean success) {
        syncState.setInProgress(false);
        syncState.setScheduled(false);
        syncState.setHasUpdates(!success);
        syncState.notifyListeners();

        if (success) {
            syncState.onSyncFinished();
        } else {
            syncState.onSyncFailed();
        }
    }

    /**
     * Convenient method for launching sync service
     */
    public static void scheduleUpdate(Context context) {
        App app = (App) context.getApplicationContext();
        JobScheduler jobScheduler = (JobScheduler) context
                .getSystemService(Context.JOB_SCHEDULER_SERVICE);
        
        if (jobScheduler == null) {
            Log.e(TAG, "JobScheduler is null");
            return;
        }
        
        JobInfo jobInfo = new JobInfo.Builder(
                JOB_ID,
                new ComponentName(context, SyncService.class)
        )
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY) // Changed to ANY for testing
                .setPersisted(false)
                .build();
        
        int result = jobScheduler.schedule(jobInfo);
        if (result == JobScheduler.RESULT_SUCCESS) {
            Log.d(TAG, "Job scheduled successfully");
            app.getSyncState().setScheduled(true);
            app.getSyncState().notifyListeners();
        } else {
            Log.e(TAG, "Failed to schedule job, result: " + result);
            // Try to start immediately if scheduling fails
            startSyncImmediately(context);
        }
    }
    
    private static void startSyncImmediately(Context context) {
        App app = (App) context.getApplicationContext();
        SyncState syncState = app.getSyncState();
        RandomGalleryClient client = app.getGalleryClient();
        
        syncState.setInProgress(true);
        syncState.notifyListeners();
        
        new Thread(() -> {
            boolean success = false;
            try {
                success = client.syncGallery(percentage -> {
                    syncState.setProgressPercentage(percentage);
                    syncState.notifyListeners();
                });
            } catch (Exception e) {
                Log.e(TAG, "Error syncing gallery", e);
            }
            
            syncState.setInProgress(false);
            syncState.setScheduled(false);
            syncState.setHasUpdates(!success);
            syncState.notifyListeners();
            
            if (success) {
                syncState.onSyncFinished();
            } else {
                syncState.onSyncFailed();
            }
        }).start();
    }

    static boolean isScheduled(Context context) {
        JobScheduler jobScheduler = (JobScheduler)
                context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        List<JobInfo> jobs = jobScheduler.getAllPendingJobs();
        for (JobInfo job : jobs) {
            if (job.getId() == JOB_ID) return true;
        }
        return false;
    }
}

