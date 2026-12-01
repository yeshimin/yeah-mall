package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.common.utils.WebContextUtils;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.SysStorageRepo;
import com.yeshimin.yeahboot.storage.StorageGetResult;
import com.yeshimin.yeahboot.storage.StorageManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ProductVideoValidationService {

    private static final long MAX_VIDEO_SIZE = 50L * 1024 * 1024;
    private static final long MAX_COVER_SIZE = 10L * 1024 * 1024;

    private final StorageManager storageManager;
    private final SysStorageRepo sysStorageRepo;

    public void validate(String videoFileKey, String coverFileKey) {
        if (StrUtil.isNotBlank(videoFileKey)) {
            validateFile(videoFileKey, true);
        }
        if (StrUtil.isNotBlank(coverFileKey)) {
            validateFile(coverFileKey, false);
        }
    }

    private void validateFile(String fileKey, boolean video) {
        SysStorageEntity storage = sysStorageRepo.getOneByFileKey(fileKey);
        String operator = WebContextUtils.getUsername();
        if (StrUtil.isBlank(operator) || !operator.equals(storage.getCreateBy())) {
            throw new BaseException(video ? "无权使用该商品视频文件" : "无权使用该视频封面文件");
        }
        if (!Boolean.TRUE.equals(storage.getIsPublic())) {
            throw new BaseException(video ? "商品视频必须为可公开访问的文件" : "视频封面必须为可公开访问的文件");
        }

        String suffix = StrUtil.blankToDefault(storage.getSuffix(), "").toLowerCase(Locale.ROOT);
        if (video) {
            if (!"mp4".equals(suffix) || !StrUtil.endWithIgnoreCase(storage.getOriginalName(), ".mp4")) {
                throw new BaseException("商品视频仅支持MP4格式");
            }
            validateContent(fileKey, storage, MAX_VIDEO_SIZE, true);
        } else {
            if (!Arrays.asList("jpg", "jpeg", "png", "webp").contains(suffix)) {
                throw new BaseException("视频封面仅支持JPG、PNG或WebP图片");
            }
            validateContent(fileKey, storage, MAX_COVER_SIZE, false);
        }
    }

    private void validateContent(String fileKey, SysStorageEntity storage, long maxSize, boolean video) {
        StorageGetResult result = storageManager.get(fileKey, storage);
        if (result.isRedirect() || result.getInputStream() == null) {
            throw new BaseException(video ? "商品视频文件无法校验" : "视频封面文件无法校验");
        }
        try (InputStream input = result.getInputStream()) {
            byte[] header = new byte[12];
            int read = readFully(input, header);
            long size = read;
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                size += count;
                if (size > maxSize) {
                    throw new BaseException(video ? "商品视频大小不能超过50MB" : "视频封面大小不能超过10MB");
                }
            }
            boolean validHeader = video
                    ? read >= 12 && new String(header, 4, 4, StandardCharsets.US_ASCII).equals("ftyp")
                    : validImageHeader(read, header);
            if (!validHeader) {
                throw new BaseException(video ? "商品视频文件内容无效" : "视频封面文件内容无效");
            }
        } catch (IOException exception) {
            throw new BaseException(video ? "商品视频文件读取失败" : "视频封面文件读取失败");
        }
    }

    private int readFully(InputStream input, byte[] target) throws IOException {
        int read = 0;
        while (read < target.length) {
            int count = input.read(target, read, target.length - read);
            if (count == -1) {
                break;
            }
            read += count;
        }
        return read;
    }

    private boolean validImageHeader(int length, byte[] header) {
        if (length >= 3 && (header[0] & 0xff) == 0xff && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff) {
            return true;
        }
        if (length >= 8 && Arrays.equals(Arrays.copyOf(header, 8),
                new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a})) {
            return true;
        }
        return length >= 12 && new String(header, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(header, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
    }
}
