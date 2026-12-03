package com.rq.tuyunthinktank.manage.upload;

import cn.hutool.core.util.StrUtil;
import com.rq.tuyunthinktank.config.CosClientConfig;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.qcloud.cos.COSClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** 图片替换或删除后清理对应的本地和对象存储文件。 */
@Slf4j
@Component
public class PictureStorageCleanup {

    private final CosClientConfig cosClientConfig;
    private final COSClient cosClient;
    private final LocalPictureStorage localPictureStorage;

    public PictureStorageCleanup(CosClientConfig cosClientConfig, COSClient cosClient,
                                 LocalPictureStorage localPictureStorage) {
        this.cosClientConfig = cosClientConfig;
        this.cosClient = cosClient;
        this.localPictureStorage = localPictureStorage;
    }

    public void clearPictureFile(Picture picture) {
        if (picture == null || StrUtil.isBlank(picture.getUrl())) {
            return;
        }
        try {
            String url = picture.getUrl();
            if (localPictureStorage.deleteByUrl(url)) {
                log.info("已删除本地回退图片文件: {}", url);
                return;
            }
            String host = cosClientConfig.getHost();
            if (url.startsWith(host)) {
                String filePath = url.substring(host.length() + 1);
                cosClient.deleteObject(cosClientConfig.getBucket(), filePath);
                log.info("已删除图片文件: {}", filePath);
            }
        } catch (Exception e) {
            log.error("删除图片文件失败, pictureId = {}", picture.getId(), e);
        }
    }
}