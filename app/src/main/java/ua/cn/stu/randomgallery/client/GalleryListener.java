package ua.cn.stu.randomgallery.client;

import java.util.List;

public interface GalleryListener {
    void onGotGalleryPhotos(List<LocalPhoto> photos);
}

