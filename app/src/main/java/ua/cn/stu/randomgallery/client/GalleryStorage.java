package ua.cn.stu.randomgallery.client;

import java.io.IOException;
import java.util.List;

public interface GalleryStorage {
    LocalPhoto savePhoto(RemotePhoto remotePhoto) throws IOException;
    List<LocalPhoto> getAllPhotos();
    void clear();
}

