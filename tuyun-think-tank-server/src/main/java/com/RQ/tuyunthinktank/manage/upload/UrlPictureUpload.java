package com.RQ.tuyunthinktank.manage.upload;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.URI;
import java.net.URL;
import java.util.Locale;

/**
 * @author RQ
 * @description 图片上传服务（URL模式）
 * @date 2025/7/16 下午7:32
 */
@Service
public class UrlPictureUpload extends PictureUploadTemplate {

    private static final int CONNECT_TIMEOUT_MILLIS = 5_000;
    private static final int READ_TIMEOUT_MILLIS = 15_000;
    private static final int BUFFER_SIZE = 8 * 1024;

    @Resource
    private TuyunProperties tuyunProperties;

    @Override
    protected void validPicture(Object inputSource) {
        String fileUrl = (String) inputSource;
        ThrowUtils.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.PARAMS_ERROR, "文件地址不能为空");
        URI uri = parseRemoteUri(fileUrl);
        validateRemoteHost(uri.getHost());
    }

    @Override
    protected String getOriginFilename(Object inputSource) {
        URI uri = parseRemoteUri((String) inputSource);
        String path = uri.getPath();
        if (StrUtil.isBlank(path)) {
            return "remote-image";
        }
        String filename = path.substring(path.lastIndexOf('/') + 1);
        return StrUtil.isBlank(filename) ? "remote-image" : FileUtil.getName(filename);
    }

    @Override
    protected void processFile(Object inputSource, File file) throws Exception {
        URI uri = parseRemoteUri((String) inputSource);
        validateRemoteHost(uri.getHost());
        HttpURLConnection connection = null;
        try {
            URL url = uri.toURL();
            connection = (HttpURLConnection) url.openConnection(Proxy.NO_PROXY);
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
            connection.setReadTimeout(READ_TIMEOUT_MILLIS);
            connection.setRequestMethod("GET");
            connection.setUseCaches(false);
            connection.setRequestProperty("Accept", "image/*");

            int statusCode = connection.getResponseCode();
            if (statusCode >= 300 && statusCode < 400) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "远程图片地址不允许重定向");
            }
            if (statusCode < 200 || statusCode >= 300) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR,
                        "远程图片下载失败，HTTP 状态码：" + statusCode);
            }

            long maxSize = tuyunProperties.getUpload().getUrlMaxSize();
            long contentLength = connection.getContentLengthLong();
            if (contentLength > maxSize) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "远程图片大小超过限制");
            }

            try (InputStream inputStream = connection.getInputStream();
                 FileOutputStream outputStream = new FileOutputStream(file)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                long totalBytes = 0L;
                int readLength;
                while ((readLength = inputStream.read(buffer)) != -1) {
                    totalBytes += readLength;
                    if (totalBytes > maxSize) {
                        throw new BusinessException(ErrorCode.PARAMS_ERROR, "远程图片大小超过限制");
                    }
                    outputStream.write(buffer, 0, readLength);
                }
            }
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private URI parseRemoteUri(String fileUrl) {
        final URI uri;
        try {
            uri = URI.create(fileUrl.trim());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址格式不正确");
        }
        String scheme = uri.getScheme();
        if (scheme == null
                || (!"http".equals(scheme.toLowerCase(Locale.ROOT))
                && !"https".equals(scheme.toLowerCase(Locale.ROOT)))) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "仅支持 HTTP 或 HTTPS 协议");
        }
        if (uri.isOpaque() || StrUtil.isBlank(uri.getHost())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址主机不能为空");
        }
        if (StrUtil.isNotBlank(uri.getRawUserInfo())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址不能包含账号或密码");
        }
        return uri;
    }

    private void validateRemoteHost(String host) {
        String normalizedHost = host;
        if (normalizedHost.startsWith("[") && normalizedHost.endsWith("]")) {
            normalizedHost = normalizedHost.substring(1, normalizedHost.length() - 1);
        }
        normalizedHost = normalizedHost.toLowerCase(Locale.ROOT);
        while (normalizedHost.endsWith(".")) {
            normalizedHost = normalizedHost.substring(0, normalizedHost.length() - 1);
        }
        if ("localhost".equals(normalizedHost) || normalizedHost.endsWith(".localhost")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                    "图片地址不允许访问本机、内网、链路本地或保留地址");
        }

        final InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(normalizedHost);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址域名无法解析");
        }
        if (addresses.length == 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址域名无法解析");
        }
        for (InetAddress address : addresses) {
            if (isForbiddenAddress(address)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR,
                        "图片地址不允许访问本机、内网、链路本地或保留地址");
            }
        }
    }

    private boolean isForbiddenAddress(InetAddress address) {
        if (address == null
                || address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();
        if (bytes.length == 4) {
            return isForbiddenIpv4(bytes, 0);
        }
        if (bytes.length != 16) {
            return true;
        }

        // IPv4 映射的 IPv6 地址也必须套用同一套内网地址规则
        boolean ipv4Mapped = true;
        for (int i = 0; i < 10; i++) {
            if (bytes[i] != 0) {
                ipv4Mapped = false;
                break;
            }
        }
        if (ipv4Mapped && (bytes[10] & 0xFF) == 0xFF && (bytes[11] & 0xFF) == 0xFF) {
            return isForbiddenIpv4(bytes, 12);
        }

        // 拒绝 IPv6 唯一本地地址（fc00::/7）和已废弃的站点本地地址
        int firstByte = bytes[0] & 0xFF;
        int secondByte = bytes[1] & 0xFF;
        return (firstByte & 0xFE) == 0xFC
                || (firstByte == 0xFE && (secondByte & 0xC0) == 0xC0);
    }

    private boolean isForbiddenIpv4(byte[] bytes, int offset) {
        int first = bytes[offset] & 0xFF;
        int second = bytes[offset + 1] & 0xFF;
        return first == 0
                || first == 10
                || first == 127
                || (first == 169 && second == 254)
                || (first == 172 && second >= 16 && second <= 31)
                || (first == 192 && second == 168);
    }
}
