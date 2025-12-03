package ua.cn.stu.randomgallery.app;

import android.app.Application;
import android.content.SharedPreferences;
import com.squareup.picasso.Picasso;
import ua.cn.stu.randomgallery.app.sync.SyncState;
import ua.cn.stu.randomgallery.client.GalleryStorage;
import ua.cn.stu.randomgallery.client.RandomGalleryClient;
import java.util.UUID;

public class App extends Application {
    private static final String GALLERY_ID = "GALLERY_ID";

    private RandomGalleryClient galleryClient;
    private Picasso picasso;
    private SyncState syncState;

    @Override
    public void onCreate() {
        super.onCreate();
        // called on App start
        // creating sync state
        syncState = new SyncState(this);

        // getting Gallery ID. If it does not exist,
        // create a new random Gallery ID
        SharedPreferences preferences = getSharedPreferences("app_prefs", MODE_PRIVATE);
        String galleryId = preferences.getString(GALLERY_ID, "");
        if (galleryId.isEmpty()) {
            galleryId = generateNewGalleryId();
            preferences.edit()
                    .putString(GALLERY_ID, galleryId)
                    .apply();
        }

        // initializing Gallery client with the custom storage
        GalleryStorage galleryStorage = createStorage();
        galleryClient = new RandomGalleryClient(galleryId, galleryStorage);

        // initializing request handler for Picasso library.
        // it will load images into ImageViews
        GalleryRequestHandler requestHandler = new GalleryRequestHandler();
        galleryClient.addListener(requestHandler);

        // instantiating Picasso for loading images
        picasso = new Picasso.Builder(this)
                .addRequestHandler(requestHandler)
                .build();
    }

    public SyncState getSyncState() {
        // holds the background service state
        return syncState;
    }

    public RandomGalleryClient getGalleryClient() {
        // client which provides methods for working with gallery
        return galleryClient;
    }

    public Picasso getPicasso() {
        // Picasso library is used to prepare and display images
        return picasso;
    }

    // ---
    private GalleryStorage createStorage() {
        // Implementation of GalleryStorage
        return new FileGalleryStorage(this);
    }

    private String generateNewGalleryId() {
        return UUID.randomUUID().toString();
    }
}

