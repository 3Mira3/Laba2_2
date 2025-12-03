package ua.cn.stu.randomgallery.app;

import android.content.Context;
import android.util.Log;
import ua.cn.stu.randomgallery.client.GalleryStorage;
import ua.cn.stu.randomgallery.client.LocalPhoto;
import ua.cn.stu.randomgallery.client.RemotePhoto;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class FileGalleryStorage implements GalleryStorage {
    private static final String TAG = "FileGalleryStorage";
    private static final String GALLERY_DIR = "gallery";
    private final File galleryDir;
    private final Context context;

    public FileGalleryStorage(Context context) {
        this.context = context;
        this.galleryDir = new File(context.getFilesDir(), GALLERY_DIR);
        if (!galleryDir.exists()) {
            galleryDir.mkdirs();
        }
    }

    @Override
    public LocalPhoto savePhoto(RemotePhoto remotePhoto) throws IOException {
        String localId = remotePhoto.getId();
        File imageFile = new File(galleryDir, localId + ".jpg");
        File metadataFile = new File(galleryDir, localId + ".txt");

        // Download and save image
        downloadImage(remotePhoto.getUrl(), imageFile);

        // Save metadata (name)
        try (FileOutputStream fos = new FileOutputStream(metadataFile)) {
            fos.write(remotePhoto.getName().getBytes("UTF-8"));
        }

        return new LocalPhotoImpl(localId, remotePhoto.getName(), imageFile);
    }

    @Override
    public List<LocalPhoto> getAllPhotos() {
        List<LocalPhoto> photos = new ArrayList<>();
        File[] files = galleryDir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.getName().endsWith(".jpg")) {
                    String localId = file.getName().replace(".jpg", "");
                    File metadataFile = new File(galleryDir, localId + ".txt");
                    String name = localId; // default name
                    if (metadataFile.exists()) {
                        try (FileInputStream fis = new FileInputStream(metadataFile)) {
                            byte[] buffer = new byte[fis.available()];
                            fis.read(buffer);
                            name = new String(buffer, "UTF-8");
                        } catch (IOException e) {
                            Log.e(TAG, "Error reading metadata", e);
                        }
                    }
                    photos.add(new LocalPhotoImpl(localId, name, file));
                }
            }
        }
        return photos;
    }

    @Override
    public void clear() {
        File[] files = galleryDir.listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
    }

    private void downloadImage(String imageUrl, File destination) throws IOException {
        HttpURLConnection connection = null;
        InputStream inputStream = null;
        FileOutputStream outputStream = null;

        try {
            URL url = new URL(imageUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(10000); // 10 seconds
            connection.setReadTimeout(10000); // 10 seconds
            connection.setRequestProperty("User-Agent", "RandomGallery/1.0");
            connection.connect();

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException("Server returned HTTP " + responseCode);
            }

            inputStream = connection.getInputStream();
            outputStream = new FileOutputStream(destination);

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e) {
                    Log.e(TAG, "Error closing input stream", e);
                }
            }
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (IOException e) {
                    Log.e(TAG, "Error closing output stream", e);
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static class LocalPhotoImpl implements LocalPhoto {
        private final String localId;
        private final String name;
        private final File imageFile;

        public LocalPhotoImpl(String localId, String name, File imageFile) {
            this.localId = localId;
            this.name = name;
            this.imageFile = imageFile;
        }

        @Override
        public String getLocalId() {
            return localId;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public InputStream openImage() throws IOException {
            return new FileInputStream(imageFile);
        }
    }
}

