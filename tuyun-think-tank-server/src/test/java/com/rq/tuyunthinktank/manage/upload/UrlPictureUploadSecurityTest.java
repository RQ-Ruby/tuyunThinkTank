package com.rq.tuyunthinktank.manage.upload;

import com.rq.tuyunthinktank.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UrlPictureUploadSecurityTest {

    private final UrlPictureUpload upload = new UrlPictureUpload();

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost/image.png",
            "http://127.0.0.1/image.png",
            "http://127.1.2.3/image.png",
            "http://10.1.2.3/image.png",
            "http://172.16.0.1/image.png",
            "http://172.31.255.254/image.png",
            "http://192.168.1.10/image.png",
            "http://169.254.1.1/image.png",
            "http://0.0.0.0/image.png",
            "http://[::1]/image.png",
            "http://[fe80::1]/image.png",
            "http://[fc00::1]/image.png",
            "http://[fd12:3456::1]/image.png",
            "http://[::ffff:127.0.0.1]/image.png"
    })
    void rejectsLocalAndPrivateAddresses(String url) {
        BusinessException exception = assertThrows(BusinessException.class, () -> upload.validPicture(url));
        assertTrue(exception.getMessage().contains("不允许"));
    }

    @Test
    void rejectsUnsupportedProtocol() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> upload.validPicture("ftp://example.com/image.png"));
        assertTrue(exception.getMessage().contains("HTTP"));
    }

    @Test
    void rejectsCredentialsInUrl() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> upload.validPicture("https://user:password@example.com/image.png"));
        assertTrue(exception.getMessage().contains("账号或密码"));
    }

    @Test
    void acceptsPublicAddressLiteral() {
        assertDoesNotThrow(() -> upload.validPicture("https://8.8.8.8/image.png"));
    }
}
