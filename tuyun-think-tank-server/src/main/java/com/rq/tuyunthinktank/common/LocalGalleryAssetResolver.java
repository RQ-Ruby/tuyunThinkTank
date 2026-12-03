package com.rq.tuyunthinktank.common;

import cn.hutool.core.util.StrUtil;
import com.rq.tuyunthinktank.config.TuyunProperties;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 将数据库中的 /gallery/ 相对地址解析为本地真实素材文件。
 *
 * <p>开发机可能从仓库根目录启动，也可能从后端目录启动；部署后前端文件位于
 * 后端目录同级的 tuyun-think-tank-web/gallery。这里统一按候选根目录查找，
 * 不依赖单一工作目录，也避免相对路径被拼接成错误位置。</p>
 */
@Component
public class LocalGalleryAssetResolver {

    private static final String GALLERY_PREFIX = "/gallery/";

    @Resource
    private TuyunProperties properties;

    /**
     * 解析本地图库地址；不是本地 gallery 地址或文件不存在时返回 null。
     */
    public Path resolve(String url) {
        if (StrUtil.isBlank(url) || !url.startsWith(GALLERY_PREFIX)) {
            return null;
        }
        String relative = url.substring(GALLERY_PREFIX.length()).split("[?#]", 2)[0];
        Path relativePath = Paths.get(relative).normalize();
        if (relative.isEmpty() || relativePath.isAbsolute() || relativePath.startsWith("..")) {
            return null;
        }

        for (Path root : candidateRoots()) {
            Path file = root.resolve(relativePath).normalize();
            if (file.startsWith(root) && Files.isRegularFile(file)) {
                return file;
            }
        }
        return null;
    }

    private Set<Path> candidateRoots() {
        Set<Path> roots = new LinkedHashSet<>();
        Path cwd = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();

        String configured = properties == null || properties.getUpload() == null
                ? null : properties.getUpload().getLocalStorageRoot();
        if (StrUtil.isNotBlank(configured)) {
            Path uploadRoot = Paths.get(configured).toAbsolutePath().normalize();
            if (uploadRoot.getParent() != null) {
                roots.add(uploadRoot.getParent());
            }
        }

        // 本地从仓库根目录或后端目录启动时都能找到素材。
        roots.add(cwd.resolve("../tuyun-think-tank-web/public/gallery").normalize());
        roots.add(cwd.resolve("tuyun-think-tank-web/public/gallery").normalize());
        roots.add(cwd.resolve("../tuyun-think-tank-web/gallery").normalize());
        roots.add(cwd.resolve("public/gallery").normalize());
        roots.add(cwd.resolve("gallery").normalize());
        return roots;
    }
}
