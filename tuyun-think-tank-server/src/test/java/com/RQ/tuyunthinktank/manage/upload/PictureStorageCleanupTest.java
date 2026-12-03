package com.RQ.tuyunthinktank.manage.upload;

import com.RQ.tuyunthinktank.config.CosClientConfig;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.qcloud.cos.COSClient;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PictureStorageCleanupTest {

    private final COSClient cosClient = mock(COSClient.class);
    private final LocalPictureStorage localPictureStorage = mock(LocalPictureStorage.class);

    @Test
    void localDeletionDoesNotTouchObjectStorage() {
        CosClientConfig config = config();
        Picture picture = picture("https://img.example.com/a.png");
        when(localPictureStorage.deleteByUrl(picture.getUrl())).thenReturn(true);
        PictureStorageCleanup cleanup = new PictureStorageCleanup(config, cosClient, localPictureStorage);

        cleanup.clearPictureFile(picture);

        verify(localPictureStorage).deleteByUrl(picture.getUrl());
        verify(cosClient, never()).deleteObject("bucket", "a.png");
    }

    @Test
    void matchingCosUrlIsDeletedFromConfiguredBucket() {
        CosClientConfig config = config();
        Picture picture = picture("https://img.example.com/folder/a.png");
        when(localPictureStorage.deleteByUrl(picture.getUrl())).thenReturn(false);
        PictureStorageCleanup cleanup = new PictureStorageCleanup(config, cosClient, localPictureStorage);

        cleanup.clearPictureFile(picture);

        verify(cosClient).deleteObject("bucket", "folder/a.png");
    }

    @Test
    void blankUrlIsIgnored() {
        PictureStorageCleanup cleanup = new PictureStorageCleanup(config(), cosClient, localPictureStorage);

        cleanup.clearPictureFile(picture(null));

        verify(localPictureStorage, never()).deleteByUrl(org.mockito.ArgumentMatchers.anyString());
    }

    private CosClientConfig config() {
        CosClientConfig config = new CosClientConfig();
        config.setHost("https://img.example.com");
        config.setBucket("bucket");
        return config;
    }

    private Picture picture(String url) {
        Picture picture = new Picture();
        picture.setId(1L);
        picture.setUrl(url);
        return picture;
    }
}