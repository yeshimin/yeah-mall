package com.yeshimin.yeahboot.app.controller;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.service.BusinessUploadPolicyService;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.storage.StorageManager;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppFileStorageControllerTest {

    @Mock
    private StorageManager storageManager;

    private AppFileStorageController controller;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties();
        StorageProperties.Biz biz = new StorageProperties.Biz();
        StorageProperties.BizAppCommon appCommon = new StorageProperties.BizAppCommon();
        appCommon.setBucket("app-bucket");
        biz.setAppCommon(appCommon);
        properties.setBiz(biz);
        controller = new AppFileStorageController(storageManager, properties, new BusinessUploadPolicyService());
    }

    @Test
    void appliesAfterSalePolicyBeforePublicUpload() {
        MockMultipartFile file = new MockMultipartFile("file", "proof.png", "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        SysStorageEntity stored = new SysStorageEntity();
        stored.setSuccess(true);
        stored.setFileKey("file-key");
        when(storageManager.put(eq("app-bucket"), any(), eq(file), isNull(), eq(true), eq(false))).thenReturn(stored);

        controller.upload(file, "APP_AFTER_SALE");

        verify(storageManager).put(eq("app-bucket"), any(), eq(file), isNull(), eq(true), eq(false));
    }

    @Test
    void rejectsSpoofedImageBeforeStorage() {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[]{1, 2, 3});

        assertThrows(BaseException.class, () -> controller.upload(file, "APP_AVATAR"));

        verifyNoInteractions(storageManager);
    }
}
