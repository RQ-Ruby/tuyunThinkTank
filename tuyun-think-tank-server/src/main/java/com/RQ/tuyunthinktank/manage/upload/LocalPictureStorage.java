package com.RQ.tuyunthinktank.manage.upload;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.dto.file.UploadPictureResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/** 本地文件存储回退：COS 不可用时仍能完成本地开发和审批测试。 */
@Slf4j
@Component
public class LocalPictureStorage {

    @Resource
    private TuyunProperties properties;

    public UploadPictureResult store(String originFilename, File tempFile, String extension) {
        TuyunProperties.Upload config = properties.getUpload();
        Path root = Paths.get(config.getLocalStorageRoot()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
            String filename = System.currentTimeMillis() + "_" + Long.toHexString(Double.doubleToLongBits(Math.random())) + "." + extension;
            Path target = root.resolve(filename).normalize();
            if (!target.startsWith(root)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "本地图片路径非法");
            }
            Files.copy(tempFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            int[] dimensions = dimensions(tempFile);
            UploadPictureResult result = new UploadPictureResult();
            result.setPicName(StrUtil.blankToDefault(FileUtil.mainName(originFilename), "image"));
            result.setPicWidth(dimensions[0]);
            result.setPicHeight(dimensions[1]);
            result.setPicScale(dimensions[1] > 0 ? Math.round(dimensions[0] * 100.0 / dimensions[1]) / 100.0 : 1.0);
            result.setPicFormat(extension);
            result.setPicSize(Files.size(target));
            String url = StrUtil.removeSuffix(config.getLocalUrlPrefix(), "/") + "/" + filename;
            result.setUrl(url);
            result.setThumbnailUrl(url);
            log.info("COS 不可用，图片已保存到本地回退目录: {}", target);
            return result;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("本地图片保存失败，path={}", root, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "本地图片保存失败");
        }
    }

    public boolean deleteByUrl(String url) {
        if (StrUtil.isBlank(url)) return false;
        String prefix = StrUtil.removeSuffix(properties.getUpload().getLocalUrlPrefix(), "/") + "/";
        if (!url.startsWith(prefix)) return false;
        Path root = Paths.get(properties.getUpload().getLocalStorageRoot()).toAbsolutePath().normalize();
        Path file = root.resolve(url.substring(prefix.length())).normalize();
        if (!file.startsWith(root)) return false;
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("删除本地图片失败，url={}，error={}", url, e.getMessage());
            return false;
        }
    }

    private int[] dimensions(File file) {
        try {
            BufferedImage image = ImageIO.read(file);
            if (image != null) return new int[]{image.getWidth(), image.getHeight()};
        } catch (Exception e) {
            log.debug("ImageIO 读取图片尺寸失败，继续尝试 WebP: {}", e.getMessage());
        }
        int[] webp = webpDimensions(file);
        return webp == null ? new int[]{0, 0} : webp;
    }

    /** 解析 WebP 头；解析失败时返回 0x0，图片仍可保存和检索。 */
    private int[] webpDimensions(File file) {
        try {
            byte[] bytes;
            try (java.io.InputStream input = Files.newInputStream(file.toPath())) {
                bytes = input.readNBytes(30);
            }
            if (bytes.length < 30 || bytes[0] != 'R' || bytes[1] != 'I' || bytes[2] != 'F' || bytes[3] != 'F') return null;
            String type = new String(bytes, 12, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if ("VP8X".equals(type)) {
                return new int[]{1 + le24(bytes, 24), 1 + le24(bytes, 27)};
            }
            if ("VP8 ".equals(type)) {
                return new int[]{le16(bytes, 26) & 0x3fff, le16(bytes, 28) & 0x3fff};
            }
            if ("VP8L".equals(type) && bytes.length >= 25) {
                int bits = (bytes[21] & 0xff) | ((bytes[22] & 0xff) << 8) | ((bytes[23] & 0xff) << 16) | ((bytes[24] & 0xff) << 24);
                return new int[]{1 + (bits & 0x3fff), 1 + ((bits >>> 14) & 0x3fff)};
            }
        } catch (Exception e) {
            log.debug("WebP 尺寸解析失败: {}", e.getMessage());
        }
        return null;
    }

    private int le16(byte[] bytes, int offset) {
        return (bytes[offset] & 0xff) | ((bytes[offset + 1] & 0xff) << 8);
    }

    private int le24(byte[] bytes, int offset) {
        return (bytes[offset] & 0xff) | ((bytes[offset + 1] & 0xff) << 8) | ((bytes[offset + 2] & 0xff) << 16);
    }
}