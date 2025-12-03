package ua.cn.stu.randomgallery.client;

import java.io.InputStream;
import java.io.IOException;

public interface LocalPhoto {
    String getLocalId();
    String getName();
    InputStream openImage() throws IOException;
}

