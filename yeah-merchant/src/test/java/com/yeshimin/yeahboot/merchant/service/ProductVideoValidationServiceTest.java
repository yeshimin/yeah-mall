package com.yeshimin.yeahboot.merchant.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.common.utils.WebContextUtils;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.SysStorageRepo;
import com.yeshimin.yeahboot.storage.StorageGetResult;
import com.yeshimin.yeahboot.storage.StorageManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductVideoValidationServiceTest {

    @Mock
    private StorageManager storageManager;
    @Mock
    private SysStorageRepo sysStorageRepo;
    @InjectMocks
    private ProductVideoValidationService service;

    @BeforeEach
    void setUpContext() {
        WebContextUtils.setUsername("visual-mch");
    }

    @AfterEach
    void clearContext() {
        WebContextUtils.clear();
    }

    @Test
    void acceptsMp4WithIsoBmffHeader() {
        String key = "video-key";
        mockStorage(key, "mp4", "product.mp4", true);
        mockContent(key, mp4Header());

        assertDoesNotThrow(() -> service.validate(key, null));
    }

    @Test
    void rejectsFakeMp4Content() {
        String key = "video-key";
        mockStorage(key, "mp4", "product.mp4", true);
        mockContent(key, "not a real mp4".getBytes(StandardCharsets.US_ASCII));

        assertThrows(BaseException.class, () -> service.validate(key, null));
    }

    @Test
    void rejectsNonPublicVideo() {
        String key = "video-key";
        mockStorage(key, "mp4", "product.mp4", false);

        assertThrows(BaseException.class, () -> service.validate(key, null));
    }

    @Test
    void rejectsFileUploadedByAnotherMerchant() {
        String key = "video-key";
        mockStorage(key, "mp4", "product.mp4", true);
        SysStorageEntity storage = sysStorageRepo.getOneByFileKey(key);
        storage.setCreateBy("another-mch");

        assertThrows(BaseException.class, () -> service.validate(key, null));
    }

    @Test
    void acceptsPngCover() {
        String key = "cover-key";
        mockStorage(key, "png", "cover.png", true);
        mockContent(key, new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0});

        assertDoesNotThrow(() -> service.validate(null, key));
    }

    @Test
    void rejectsFakeImageCover() {
        String key = "cover-key";
        mockStorage(key, "jpg", "cover.jpg", true);
        mockContent(key, "not an image".getBytes(StandardCharsets.US_ASCII));

        assertThrows(BaseException.class, () -> service.validate(null, key));
    }

    @Test
    void rejectsVideoOver50Mb() {
        String key = "video-key";
        mockStorage(key, "mp4", "product.mp4", true);
        byte[] content = new byte[50 * 1024 * 1024 + 1];
        System.arraycopy(mp4Header(), 0, content, 0, 12);
        mockContent(key, content);

        assertThrows(BaseException.class, () -> service.validate(key, null));
    }

    private byte[] mp4Header() {
        return new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
    }

    private void mockStorage(String key, String suffix, String originalName, boolean isPublic) {
        SysStorageEntity storage = new SysStorageEntity();
        storage.setFileKey(key);
        storage.setSuffix(suffix);
        storage.setOriginalName(originalName);
        storage.setIsPublic(isPublic);
        storage.setCreateBy("visual-mch");
        when(sysStorageRepo.getOneByFileKey(key)).thenReturn(storage);
    }

    private void mockContent(String key, byte[] content) {
        when(storageManager.get(eq(key), any(SysStorageEntity.class)))
                .thenReturn(new StorageGetResult(new ByteArrayInputStream(content), false));
    }
}
