package ua.cn.stu.randomgallery.app.sync;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import androidx.annotation.Nullable;
import ua.cn.stu.randomgallery.app.App;
import ua.cn.stu.randomgallery.app.R;
import ua.cn.stu.randomgallery.client.RandomGalleryClient;

public class ActionsHandlerService extends Service {
    public static final String TAG = ActionsHandlerService.class.getSimpleName();
    private static final String APPLICATION_ID = "ua.cn.stu.randomgallery.app";
    public static final String ACTION_CHECK_FOR_UPDATES =
            APPLICATION_ID + ".CHECK_FOR_UPDATES";
    public static final String ACTION_CANCEL =
            APPLICATION_ID + ".CANCEL";
    public static final String EXTRA_FROM_NOTIFICATION = "FROM_NOTIFICATION";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String action = intent.getAction();
        if (action == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_CHECK_FOR_UPDATES.equals(action)) {
            boolean fromNotification = intent.getBooleanExtra(
                    EXTRA_FROM_NOTIFICATION, false);
            checkForUpdates(fromNotification);
        } else if (ACTION_CANCEL.equals(action)) {
            Toast.makeText(
                    this,
                    R.string.cancelled,
                    Toast.LENGTH_SHORT
            ).show();
            stopSelf();
        }
        // do not recreate the service
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void checkForUpdates(boolean fromNotification) {
        App app = (App) getApplicationContext();
        RandomGalleryClient client = app.getGalleryClient();

        new Thread(() -> {
            try {
                boolean hasUpdates = client.hasUpdates();
                app.getSyncState().setHasUpdates(hasUpdates);
                app.getSyncState().notifyListeners();

                if (fromNotification && hasUpdates) {
                    showToast();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error", e);
            }
            stopSelf();
        }).start();
    }

    private void showToast() {
        new Handler(Looper.getMainLooper()).post(() -> {
            Toast.makeText(
                    this,
                    R.string.update_available,
                    Toast.LENGTH_SHORT
            ).show();
        });
    }
}

