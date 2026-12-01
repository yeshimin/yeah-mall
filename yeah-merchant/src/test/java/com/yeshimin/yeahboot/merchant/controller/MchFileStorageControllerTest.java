package com.yeshimin.yeahboot.merchant.controller;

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
class MchFileStorageControllerTest {

    @Mock
    private StorageManager storageManager;

    private MchFileStorageController controller;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties();
        StorageProperties.Biz biz = new StorageProperties.Biz();
        StorageProperties.BizAppCommon appCommon = new StorageProperties.BizAppCommon();
        appCommon.setBucket("mch-bucket");
        biz.setAppCommon(appCommon);
        properties.setBiz(biz);
        controller = new MchFileStorageController(storageManager, properties, new BusinessUploadPolicyService());
    }

    @Test
    void appliesProductVideoPolicyBeforePublicUpload() {
        MockMultipartFile file = new MockMultipartFile("file", "product.mp4", "video/mp4",
                "0000ftypisom".getBytes());
        SysStorageEntity stored = new SysStorageEntity();
        stored.setSuccess(true);
        stored.setFileKey("file-key");
        when(storageManager.put(eq("mch-bucket"), any(), eq(file), isNull(), eq(true), eq(false))).thenReturn(stored);

        controller.upload(file, "MCH_PRODUCT_VIDEO");

        verify(storageManager).put(eq("mch-bucket"), any(), eq(file), isNull(), eq(true), eq(false));
    }

    @Test
    void rejectsInvalidVideoBeforeStorage() {
        MockMultipartFile file = new MockMultipartFile("file", "product.mp4", "video/mp4", new byte[]{1, 2, 3});

        assertThrows(BaseException.class, () -> controller.upload(file, "MCH_PRODUCT_VIDEO"));

        verifyNoInteractions(storageManager);
    }
}
