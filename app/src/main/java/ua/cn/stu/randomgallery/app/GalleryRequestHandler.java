package ua.cn.stu.randomgallery.app;

import android.net.Uri;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.Request;
import com.squareup.picasso.RequestHandler;
import okio.Okio;
import okio.Source;
import ua.cn.stu.randomgallery.client.GalleryListener;
import ua.cn.stu.randomgallery.client.LocalPhoto;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Custom request handler for loading images via Picasso.
 * Custom handler is used because Picasso can't load images
 * provided by {@link ua.cn.stu.randomgallery.client.GalleryStorage}.
 *
 * URI template: "gallery://{localPhotoId}"
 */
public class GalleryRequestHandler extends RequestHandler implements GalleryListener {
    private static final String SCHEME = "gallery";
    private Map<String, LocalPhoto> photos = new TreeMap<>();

    @Override
    public boolean canHandleRequest(Request data) {
        return SCHEME.equals(data.uri.getScheme());
    }

    @Override
    public synchronized Result load(Request request, int networkPolicy) throws IOException {
        // mapping requests to streams provided by the storage
        String localId = request.uri.getHost();
        LocalPhoto localPhoto = photos.get(localId);
        if (localPhoto == null)
            throw new FileNotFoundException("Unknown id: " + localId);

        Source source = Okio.source(localPhoto.openImage());
        return new Result(source, Picasso.LoadedFrom.DISK);
    }

    @Override
    public synchronized void onGotGalleryPhotos(List<LocalPhoto> photos) {
        // new photos has come, updating
        this.photos.clear();
        for (LocalPhoto localPhoto : photos) {
            this.photos.put(localPhoto.getLocalId(), localPhoto);
        }
    }

    public static String localPhotoToUrl(LocalPhoto localPhoto) {
        return SCHEME + "://" + localPhoto.getLocalId();
    }
}

