package ua.cn.stu.randomgallery.client;

import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RandomGalleryClient {
    private static final String TAG = "RandomGalleryClient";
    
    // Nature images from Unsplash (public API, no key required for basic usage)
    private static final String[] NATURE_IMAGE_URLS = {
        "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=800", // Mountain
        "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?w=800", // Forest
        "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?w=800", // Lake
        "https://images.unsplash.com/photo-1469474968028-56623f02e42e?w=800", // Landscape
        "https://images.unsplash.com/photo-1501594907352-04cda38ebc29?w=800", // Sunset
        "https://images.unsplash.com/photo-1472214103451-9374bd1c798e?w=800", // Ocean
        "https://images.unsplash.com/photo-1447752875215-b2761acb3c5d?w=800", // Trees
        "https://images.unsplash.com/photo-1511497584788-876760111969?w=800", // Valley
    };
    
    private static final String[] NATURE_NAMES = {
        "Mountain View",
        "Forest Path",
        "Peaceful Lake",
        "Beautiful Landscape",
        "Sunset Horizon",
        "Ocean Waves",
        "Green Forest",
        "Mountain Valley"
    };
    
    private final String galleryId;
    private final GalleryStorage storage;
    private final Set<GalleryListener> listeners = new HashSet<>();
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    private String lastKnownHash = "";

    public RandomGalleryClient(String galleryId, GalleryStorage storage) {
        this.galleryId = galleryId;
        this.storage = storage;
    }

    public void addListener(GalleryListener listener) {
        synchronized (listeners) {
            listeners.add(listener);
            // Notify immediately with current photos
            List<LocalPhoto> photos = storage.getAllPhotos();
            listener.onGotGalleryPhotos(photos);
        }
    }

    public void removeListener(GalleryListener listener) {
        synchronized (listeners) {
            listeners.remove(listener);
        }
    }

    public boolean hasUpdates() throws Exception {
        // Check if we have photos locally
        List<LocalPhoto> localPhotos = storage.getAllPhotos();
        // If no local photos, we have updates
        if (localPhotos.isEmpty()) {
            return true;
        }
        // Otherwise, check if remote has more photos than local
        return localPhotos.size() < NATURE_IMAGE_URLS.length;
    }

    public boolean syncGallery(ProgressCallback callback) {
        try {
            storage.clear();
            List<RemotePhoto> remotePhotos = fetchRemotePhotos();
            
            int total = remotePhotos.size();
            int current = 0;
            
            for (RemotePhoto remotePhoto : remotePhotos) {
                try {
                    storage.savePhoto(remotePhoto);
                    current++;
                    if (callback != null) {
                        int percentage = (current * 100) / total;
                        callback.onProgress(percentage);
                    }
                } catch (IOException e) {
                    Log.e(TAG, "Error saving photo: " + remotePhoto.getId(), e);
                }
            }
            
            notifyListeners();
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error syncing gallery", e);
            return false;
        }
    }

    private List<RemotePhoto> fetchRemotePhotos() {
        List<RemotePhoto> photos = new ArrayList<>();
        for (int i = 0; i < NATURE_IMAGE_URLS.length; i++) {
            final int index = i;
            photos.add(new RemotePhoto() {
                @Override
                public String getId() {
                    return "nature_" + index;
                }

                @Override
                public String getName() {
                    return NATURE_NAMES[index];
                }

                @Override
                public String getUrl() {
                    return NATURE_IMAGE_URLS[index];
                }
            });
        }
        return photos;
    }

    private void notifyListeners() {
        executorService.execute(() -> {
            List<LocalPhoto> photos = storage.getAllPhotos();
            synchronized (listeners) {
                for (GalleryListener listener : listeners) {
                    try {
                        listener.onGotGalleryPhotos(photos);
                    } catch (Exception e) {
                        Log.e(TAG, "Error notifying listener", e);
                    }
                }
            }
        });
    }

    public interface ProgressCallback {
        void onProgress(int percentage);
    }
}

