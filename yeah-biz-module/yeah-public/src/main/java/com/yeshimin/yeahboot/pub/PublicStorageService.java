package com.yeshimin.yeahboot.pub;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.enums.ErrorCodeEnum;
import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.common.common.enums.SysConfigEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.base.BaseService;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.SysStorageRepo;
import com.yeshimin.yeahboot.data.service.DynamicConfigService;
import com.yeshimin.yeahboot.storage.StorageGetResult;
import com.yeshimin.yeahboot.storage.StorageManager;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PublicStorageService extends BaseService {

    /** 查询公开存储对象元数据的数据访问入口。 */
    private final SysStorageRepo sysStorageRepo;

    /** 读取底层存储对象的统一管理器。 */
    private final StorageManager storageManager;

    /** 提供公开预览策略动态参数的运行时配置服务。 */
    private final DynamicConfigService dynamicConfigService;

    /**
     * 下载
     */
    public ResponseEntity<InputStreamResource> download(String fileKey, boolean isPublic) {
        SysStorageEntity sysStorage = sysStorageRepo.findOneByFileKey(fileKey);
        if (sysStorage == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        // 访问公开文件场景时才进行校验
        if (isPublic && !sysStorage.getIsPublic()) {
            throw new BaseException(ErrorCodeEnum.FAIL, "该文件不可公开访问");
        }
        StorageGetResult result = storageManager.get(fileKey, sysStorage);
        return super.wrap(sysStorage.getOriginalName(), result.getInputStream(), result.getRedirectUrl());
    }

    /**
     * 预览
     */
    public ResponseEntity<InputStreamResource> preview(String fileKey, boolean isPublic, String range) {
        SysStorageEntity sysStorage = sysStorageRepo.findOneByFileKey(fileKey);
        if (sysStorage == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        // 访问公开文件场景时才进行校验
        if (isPublic && !sysStorage.getIsPublic()) {
            throw new BaseException(ErrorCodeEnum.FAIL, "该文件不可公开访问");
        }
        this.validatePublicPreview(sysStorage);
        StorageGetResult result = storageManager.get(fileKey, sysStorage);
        if (result.getRedirectUrl() != null) {
            return super.wrapForPreview(sysStorage.getOriginalName(), null, result.getRedirectUrl());
        }

        InputStream inputStream = result.getInputStream();
        MediaType mediaType = this.getPreviewMediaType(sysStorage);
        Long contentLength = this.getLocalContentLength(sysStorage);
        if (StrUtil.isBlank(range) || contentLength == null) {
            return ResponseEntity.ok()
                    .headers(this.previewHeaders(mediaType, contentLength))
                    .body(this.inputStreamResource(inputStream, contentLength));
        }

        try {
            List<HttpRange> ranges = HttpRange.parseRanges(range);
            if (ranges.size() != 1) {
                inputStream.close();
                return this.rangeNotSatisfiable(contentLength);
            }
            HttpRange requested = ranges.get(0);
            long start = requested.getRangeStart(contentLength);
            long end = requested.getRangeEnd(contentLength);
            if (start > end) {
                inputStream.close();
                return this.rangeNotSatisfiable(contentLength);
            }
            this.skipFully(inputStream, start);
            long length = end - start + 1;
            InputStream partial = new BoundedInputStream(inputStream, length);
            return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                    .headers(this.previewHeaders(mediaType, length))
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .header(HttpHeaders.CONTENT_RANGE, "bytes " + start + "-" + end + "/" + contentLength)
                    .body(this.inputStreamResource(partial, length));
        } catch (IllegalArgumentException e) {
            try {
                inputStream.close();
            } catch (IOException ignored) {
                // 原始流关闭失败不覆盖 Range 校验结果。
            }
            return this.rangeNotSatisfiable(contentLength);
        } catch (IOException e) {
            throw new BaseException(ErrorCodeEnum.FAIL, "读取预览文件失败");
        }
    }

    private HttpHeaders previewHeaders(MediaType mediaType, Long contentLength) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.add("X-Content-Type-Options", "nosniff");
        if (contentLength != null) {
            headers.add(HttpHeaders.ACCEPT_RANGES, "bytes");
        }
        return headers;
    }

    private InputStreamResource inputStreamResource(InputStream inputStream, Long contentLength) {
        return new InputStreamResource(inputStream) {
            @Override
            public long contentLength() throws IOException {
                return contentLength == null ? super.contentLength() : contentLength;
            }
        };
    }

    private void skipFully(InputStream inputStream, long count) throws IOException {
        long remaining = count;
        while (remaining > 0) {
            long skipped = inputStream.skip(remaining);
            if (skipped == 0) {
                if (inputStream.read() == -1) {
                    throw new EOFException();
                }
                remaining--;
            } else {
                remaining -= skipped;
            }
        }
    }

    private MediaType getPreviewMediaType(SysStorageEntity storage) {
        String extension = FileUtil.getSuffix(StrUtil.blankToDefault(storage.getOriginalName(), ""))
                .toLowerCase(Locale.ROOT);
        if ("mp4".equals(extension)) {
            return MediaType.parseMediaType("video/mp4");
        }
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            return MediaType.IMAGE_JPEG;
        }
        if ("png".equals(extension)) {
            return MediaType.IMAGE_PNG;
        }
        if ("webp".equals(extension)) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private Long getLocalContentLength(SysStorageEntity storage) {
        if (!Objects.equals(storage.getStorageType(), StorageTypeEnum.LOCAL.getValue())) {
            return null;
        }
        try {
            return Files.size(Paths.get(storageManager.getFullPath(storage)));
        } catch (IOException e) {
            throw new BaseException(ErrorCodeEnum.FAIL, "读取预览文件失败");
        }
    }

    private ResponseEntity<InputStreamResource> rangeNotSatisfiable(long contentLength) {
        return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                .header(HttpHeaders.CONTENT_RANGE, "bytes */" + contentLength)
                .build();
    }

    private static final class BoundedInputStream extends InputStream {
        private final InputStream delegate;
        private long remaining;

        private BoundedInputStream(InputStream delegate, long length) {
            this.delegate = delegate;
            this.remaining = length;
        }

        @Override
        public int read() throws IOException {
            if (remaining == 0) {
                return -1;
            }
            int value = delegate.read();
            if (value != -1) {
                remaining--;
            }
            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            if (remaining == 0) {
                return -1;
            }
            int read = delegate.read(buffer, offset, (int) Math.min(length, remaining));
            if (read > 0) {
                remaining -= read;
            }
            return read;
        }

        @Override
        public long skip(long count) throws IOException {
            long skipped = delegate.skip(Math.min(count, remaining));
            remaining -= skipped;
            return skipped;
        }

        @Override
        public int available() throws IOException {
            return (int) Math.min(delegate.available(), remaining);
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }
    }

    /**
     * 预览入口同样按系统参数校验，避免存量公开文件绕过上传时的类型限制。
     */
    private void validatePublicPreview(SysStorageEntity storage) {
        if (!Boolean.TRUE.equals(dynamicConfigService.getBoolean(SysConfigEnum.ADMIN_STORAGE_UPLOAD_PUBLIC_PREVIEW_ENABLED))) {
            throw new BaseException(ErrorCodeEnum.FAIL, "当前未开放公开文件预览");
        }
        String extension = FileUtil.getSuffix(StrUtil.blankToDefault(storage.getOriginalName(), ""))
                .toLowerCase(Locale.ROOT);
        if (!this.getPublicPreviewAllowedExtensions().contains(extension)) {
            throw new BaseException(ErrorCodeEnum.FAIL, "当前文件类型不允许公开预览");
        }
    }

    /**
     * 读取允许公开预览的扩展名白名单。
     */
    private Set<String> getPublicPreviewAllowedExtensions() {
        return Arrays.stream(dynamicConfigService
                        .getString(SysConfigEnum.ADMIN_STORAGE_UPLOAD_PUBLIC_PREVIEW_ALLOWED_EXTENSIONS).split(","))
                .map(String::trim)
                .map(value -> value.toLowerCase(Locale.ROOT))
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toSet());
    }
}
