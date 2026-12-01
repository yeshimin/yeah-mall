package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * App 与商家通用上传的业务策略，按业务点限制类型、大小和公开性。
 */
@Service
public class BusinessUploadPolicyService {

    private static final long MB = 1024L * 1024L;
    private static final long CHAT_FILE_MAX_SIZE = 50L * MB;
    private static final int OFFICE_ARCHIVE_MAX_ENTRIES = 128;
    private static final long OFFICE_ARCHIVE_MAX_SCAN_BYTES = 8L * MB;

    private static final Set<String> IMAGE_EXTENSIONS = extensions("jpg", "jpeg", "png", "webp");
    private static final Set<String> FILE_EXTENSIONS = extensions("pdf", "txt", "doc", "docx", "xls", "xlsx", "zip");

    public enum Channel {
        APP, MCH
    }

    public enum Scene {
        APP_IMAGE(Channel.APP, 5L * MB, IMAGE_EXTENSIONS, true),
        APP_VIDEO(Channel.APP, CHAT_FILE_MAX_SIZE, Collections.singleton("mp4"), true),
        APP_FILE(Channel.APP, CHAT_FILE_MAX_SIZE, FILE_EXTENSIONS, true),
        APP_AVATAR(Channel.APP, 5L * MB, IMAGE_EXTENSIONS, true),
        APP_AFTER_SALE(Channel.APP, 5L * MB, IMAGE_EXTENSIONS, true),
        APP_REVIEW(Channel.APP, 5L * MB, IMAGE_EXTENSIONS, true),
        APP_FEEDBACK(Channel.APP, 5L * MB, IMAGE_EXTENSIONS, true),
        APP_CHAT_IMAGE(Channel.APP, 5L * MB, IMAGE_EXTENSIONS, true),
        APP_CHAT_VIDEO(Channel.APP, CHAT_FILE_MAX_SIZE, Collections.singleton("mp4"), true),
        APP_CHAT_FILE(Channel.APP, CHAT_FILE_MAX_SIZE, FILE_EXTENSIONS, true),
        MCH_IMAGE(Channel.MCH, 10L * MB, IMAGE_EXTENSIONS, true),
        MCH_VIDEO(Channel.MCH, CHAT_FILE_MAX_SIZE, Collections.singleton("mp4"), true),
        MCH_FILE(Channel.MCH, CHAT_FILE_MAX_SIZE, FILE_EXTENSIONS, true),
        MCH_SHOP_LOGO(Channel.MCH, 10L * MB, IMAGE_EXTENSIONS, true),
        MCH_PRODUCT_IMAGE(Channel.MCH, 10L * MB, IMAGE_EXTENSIONS, true),
        MCH_PRODUCT_VIDEO_COVER(Channel.MCH, 10L * MB, IMAGE_EXTENSIONS, true),
        MCH_ACTIVITY_IMAGE(Channel.MCH, 10L * MB, IMAGE_EXTENSIONS, true),
        MCH_RICH_TEXT_IMAGE(Channel.MCH, 10L * MB, IMAGE_EXTENSIONS, true),
        MCH_PRODUCT_VIDEO(Channel.MCH, CHAT_FILE_MAX_SIZE, Collections.singleton("mp4"), true),
        MCH_CHAT_IMAGE(Channel.MCH, 5L * MB, IMAGE_EXTENSIONS, true),
        MCH_CHAT_VIDEO(Channel.MCH, CHAT_FILE_MAX_SIZE, Collections.singleton("mp4"), true),
        MCH_CHAT_FILE(Channel.MCH, CHAT_FILE_MAX_SIZE, FILE_EXTENSIONS, true);

        private final Channel channel;
        private final long maxSize;
        private final Set<String> extensions;
        private final boolean publicFile;

        Scene(Channel channel, long maxSize, Set<String> extensions, boolean publicFile) {
            this.channel = channel;
            this.maxSize = maxSize;
            this.extensions = extensions;
            this.publicFile = publicFile;
        }
    }

    /**
     * 校验业务上传并返回策略指定的公开性；未传 scene 时按现有调用端的文件类别兼容执行。
     */
    public boolean validate(MultipartFile file, Channel channel, String scene) {
        if (file == null || file.isEmpty()) {
            throw new BaseException("上传文件不能为空");
        }

        Scene uploadScene = this.resolveScene(channel, scene, file.getOriginalFilename());
        if (uploadScene.maxSize > 0 && file.getSize() > uploadScene.maxSize) {
            throw new BaseException("上传文件超过大小限制");
        }

        String extension = this.getExtension(file.getOriginalFilename());
        if (!uploadScene.extensions.contains(extension)) {
            throw new BaseException("当前业务点不允许上传该文件类型");
        }
        this.validateContent(file, extension);
        return uploadScene.publicFile;
    }

    private Scene resolveScene(Channel channel, String scene, String originalName) {
        if (scene != null && !scene.trim().isEmpty()) {
            try {
                Scene resolved = Scene.valueOf(scene.trim().toUpperCase(Locale.ROOT));
                if (resolved.channel != channel) {
                    throw new BaseException("上传业务点与当前端口不匹配");
                }
                return resolved;
            } catch (IllegalArgumentException exception) {
                throw new BaseException("不支持的上传业务点");
            }
        }

        String extension = this.getExtension(originalName);
        if (IMAGE_EXTENSIONS.contains(extension)) {
            return channel == Channel.APP ? Scene.APP_IMAGE : Scene.MCH_IMAGE;
        }
        if ("mp4".equals(extension)) {
            return channel == Channel.APP ? Scene.APP_VIDEO : Scene.MCH_VIDEO;
        }
        if (FILE_EXTENSIONS.contains(extension)) {
            return channel == Channel.APP ? Scene.APP_FILE : Scene.MCH_FILE;
        }
        throw new BaseException("当前业务点不允许上传该文件类型");
    }

    private void validateContent(MultipartFile file, String extension) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = this.readHeader(input);
            if (IMAGE_EXTENSIONS.contains(extension)) {
                this.validateImage(header, extension);
            } else if ("mp4".equals(extension)) {
                if (header.length < 12 || !"ftyp".equals(new String(header, 4, 4, StandardCharsets.US_ASCII))) {
                    throw new BaseException("文件内容与扩展名不匹配");
                }
            } else if ("pdf".equals(extension)) {
                this.requireHeader(header, new byte[]{0x25, 0x50, 0x44, 0x46});
            } else if ("doc".equals(extension) || "xls".equals(extension)) {
                this.requireHeader(header, new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                        (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1});
            } else if ("zip".equals(extension) || "docx".equals(extension) || "xlsx".equals(extension)) {
                this.requireHeader(header, new byte[]{0x50, 0x4B});
                if ("docx".equals(extension)) {
                    this.validateOfficeArchive(file, "word/document.xml");
                } else if ("xlsx".equals(extension)) {
                    this.validateOfficeArchive(file, "xl/workbook.xml");
                }
            } else if ("txt".equals(extension)) {
                this.validateText(file);
            }
        } catch (BaseException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new BaseException("读取上传文件失败");
        }
    }

    private void validateImage(byte[] header, String extension) {
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            this.requireHeader(header, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
        } else if ("png".equals(extension)) {
            this.requireHeader(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        } else if (header.length < 12 || !"RIFF".equals(new String(header, 0, 4, StandardCharsets.US_ASCII))
                || !"WEBP".equals(new String(header, 8, 4, StandardCharsets.US_ASCII))) {
            throw new BaseException("文件内容与扩展名不匹配");
        }
    }

    private void validateText(MultipartFile file) throws IOException {
        byte[] content = file.getBytes();
        for (byte value : content) {
            if (value == 0) {
                throw new BaseException("文本文件内容不合法");
            }
        }
        // 严格解码可避免把二进制文件仅通过扩展名伪装成 txt。
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content));
        } catch (CharacterCodingException exception) {
            throw new BaseException("文本文件内容不合法");
        }
    }

    private void validateOfficeArchive(MultipartFile file, String mainDocumentEntry) throws IOException {
        boolean hasContentTypes = false;
        boolean hasMainDocument = false;
        int entryCount = 0;
        long scannedBytes = 0;
        byte[] buffer = new byte[8192];
        try (InputStream input = file.getInputStream(); ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (++entryCount > OFFICE_ARCHIVE_MAX_ENTRIES) {
                    throw new BaseException("Office文档结构不合法");
                }
                hasContentTypes = hasContentTypes || "[Content_Types].xml".equals(entry.getName());
                hasMainDocument = hasMainDocument || mainDocumentEntry.equals(entry.getName());
                int count;
                while ((count = zip.read(buffer)) != -1) {
                    scannedBytes += count;
                    if (scannedBytes > OFFICE_ARCHIVE_MAX_SCAN_BYTES) {
                        throw new BaseException("Office文档结构不合法");
                    }
                }
                if (hasContentTypes && hasMainDocument) {
                    return;
                }
            }
        }
        throw new BaseException("文件内容与扩展名不匹配");
    }

    private byte[] readHeader(InputStream input) throws IOException {
        byte[] header = new byte[16];
        int offset = 0;
        while (offset < header.length) {
            int count = input.read(header, offset, header.length - offset);
            if (count == -1) {
                break;
            }
            offset += count;
        }
        return Arrays.copyOf(header, offset);
    }

    private void requireHeader(byte[] header, byte[] expected) {
        if (header.length < expected.length) {
            throw new BaseException("文件内容与扩展名不匹配");
        }
        for (int index = 0; index < expected.length; index++) {
            if (header[index] != expected[index]) {
                throw new BaseException("文件内容与扩展名不匹配");
            }
        }
    }

    private String getExtension(String originalName) {
        if (originalName == null) {
            return "";
        }
        int dot = originalName.lastIndexOf('.');
        return dot < 0 || dot == originalName.length() - 1
                ? "" : originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static Set<String> extensions(String... values) {
        return Collections.unmodifiableSet(Arrays.stream(values).collect(Collectors.toSet()));
    }

    @SafeVarargs
    private static Set<String> union(Set<String>... sets) {
        return Collections.unmodifiableSet(Arrays.stream(sets).flatMap(Set::stream).collect(Collectors.toSet()));
    }
}
