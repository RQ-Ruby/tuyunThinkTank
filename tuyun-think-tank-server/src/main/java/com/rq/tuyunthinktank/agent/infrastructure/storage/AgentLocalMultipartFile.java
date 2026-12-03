package com.rq.tuyunthinktank.agent.infrastructure.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

/** 将已落盘的 Agent 附件适配成现有图片上传服务需要的 MultipartFile。 */
public class AgentLocalMultipartFile implements MultipartFile {
    private final String name;
    private final String originalFilename;
    private final String contentType;
    private final byte[] bytes;

    public AgentLocalMultipartFile(String name, String originalFilename, String contentType, byte[] bytes) {
        this.name = name;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.bytes = bytes == null ? new byte[0] : bytes;
    }

    public static AgentLocalMultipartFile from(String name, File file, String contentType) throws IOException {
        return new AgentLocalMultipartFile(name, file.getName(), contentType, Files.readAllBytes(file.toPath()));
    }

    @Override public String getName() { return name; }
    @Override public String getOriginalFilename() { return originalFilename; }
    @Override public String getContentType() { return contentType; }
    @Override public boolean isEmpty() { return bytes.length == 0; }
    @Override public long getSize() { return bytes.length; }
    @Override public byte[] getBytes() { return bytes; }
    @Override public InputStream getInputStream() { return new ByteArrayInputStream(bytes); }
    @Override public void transferTo(File dest) throws IOException {
        try (FileOutputStream out = new FileOutputStream(dest)) { out.write(bytes); }
    }
}