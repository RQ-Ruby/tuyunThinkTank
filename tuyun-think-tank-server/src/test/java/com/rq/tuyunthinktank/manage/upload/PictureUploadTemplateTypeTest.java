package com.rq.tuyunthinktank.manage.upload;

import com.rq.tuyunthinktank.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PictureUploadTemplateTypeTest {

    private static final byte[] PNG_1X1 = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");

    private static final byte[] WEBP_HEADER = new byte[]{
            0x52, 0x49, 0x46, 0x46, 0x04, 0x00, 0x00, 0x00,
            0x57, 0x45, 0x42, 0x50
    };

    private final PictureUploadTemplate template = new StubPictureUploadTemplate();

    @Test
    void detectsRealPngContent() throws Exception {
        File file = tempFile(PNG_1X1);
        try {
            assertEquals("png", template.detectPictureExtension(file, ""));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void detectsWebpMagicHeader() throws Exception {
        File file = tempFile(WEBP_HEADER);
        try {
            assertEquals("webp", template.detectPictureExtension(file, "webp"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void rejectsExtensionThatDoesNotMatchContent() throws Exception {
        File file = tempFile(PNG_1X1);
        try {
            BusinessException exception = assertThrows(BusinessException.class,
                    () -> template.detectPictureExtension(file, "jpg"));
            assertTrue(exception.getMessage().contains("扩展名与实际内容不一致"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void rejectsNonPictureContentEvenWithImageExtension() throws Exception {
        File file = tempFile("not an image".getBytes(StandardCharsets.UTF_8));
        try {
            BusinessException exception = assertThrows(BusinessException.class,
                    () -> template.detectPictureExtension(file, "png"));
            assertTrue(exception.getMessage().contains("不是受支持的图片"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    private File tempFile(byte[] content) throws Exception {
        File file = File.createTempFile("tuyun-type-", ".upload");
        Files.write(file.toPath(), content);
        return file;
    }

    private static class StubPictureUploadTemplate extends PictureUploadTemplate {
        @Override
        protected void validPicture(Object inputSource) {
        }

        @Override
        protected String getOriginFilename(Object inputSource) {
            return "test.png";
        }

        @Override
        protected void processFile(Object inputSource, File tempFile) {
        }
    }
}
