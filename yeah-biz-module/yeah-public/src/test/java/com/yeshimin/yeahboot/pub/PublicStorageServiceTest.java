package com.yeshimin.yeahboot.pub;

import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.common.common.enums.SysConfigEnum;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.SysStorageRepo;
import com.yeshimin.yeahboot.data.service.DynamicConfigService;
import com.yeshimin.yeahboot.storage.StorageGetResult;
import com.yeshimin.yeahboot.storage.StorageManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicStorageServiceTest {

    private static final String FILE_KEY = "video-key";
    private static final byte[] CONTENT = "0123456789".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private SysStorageRepo sysStorageRepo;
    @Mock
    private StorageManager storageManager;
    @Mock
    private DynamicConfigService dynamicConfigService;
    @InjectMocks
    private PublicStorageService service;

    @TempDir
    private Path tempDir;

    private SysStorageEntity storage;

    @BeforeEach
    void setUp() throws Exception {
        Path file = Files.write(tempDir.resolve("video.mp4"), CONTENT);
        storage = new SysStorageEntity();
        storage.setFileKey(FILE_KEY);
        storage.setStorageType(StorageTypeEnum.LOCAL.getValue());
        storage.setSuffix("mp4");
        storage.setOriginalName("product.mp4");
        storage.setIsPublic(true);

        when(sysStorageRepo.findOneByFileKey(FILE_KEY)).thenReturn(storage);
        when(dynamicConfigService.getBoolean(any(SysConfigEnum.class))).thenReturn(true);
        when(dynamicConfigService.getString(any(SysConfigEnum.class))).thenReturn("mp4,png");
        when(storageManager.getFullPath(storage)).thenReturn(file.toString());
    }

    @Test
    void servesMp4WithVideoMimeTypeAndByteLength() throws Exception {
        when(storageManager.get(eq(FILE_KEY), eq(storage)))
                .thenReturn(new StorageGetResult(new ByteArrayInputStream(CONTENT), false));

        ResponseEntity<InputStreamResource> response = service.preview(FILE_KEY, true, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.parseMediaType("video/mp4"), response.getHeaders().getContentType());
        assertEquals("bytes", response.getHeaders().getFirst(HttpHeaders.ACCEPT_RANGES));
        assertEquals(CONTENT.length, response.getBody().contentLength());
        assertArrayEquals(CONTENT, StreamUtils.copyToByteArray(response.getBody().getInputStream()));
    }

    @Test
    void servesSingleByteRangeForVideoSeeking() throws Exception {
        when(storageManager.get(eq(FILE_KEY), eq(storage)))
                .thenReturn(new StorageGetResult(new ByteArrayInputStream(CONTENT), false));

        ResponseEntity<InputStreamResource> response = service.preview(FILE_KEY, true, "bytes=2-5");

        assertEquals(HttpStatus.PARTIAL_CONTENT, response.getStatusCode());
        assertEquals("bytes 2-5/10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
        assertEquals(4, response.getBody().contentLength());
        assertArrayEquals("2345".getBytes(StandardCharsets.US_ASCII),
                StreamUtils.copyToByteArray(response.getBody().getInputStream()));
    }

    @Test
    void rejectsUnsatisfiableByteRange() {
        when(storageManager.get(eq(FILE_KEY), eq(storage)))
                .thenReturn(new StorageGetResult(new ByteArrayInputStream(CONTENT), false));

        ResponseEntity<InputStreamResource> response = service.preview(FILE_KEY, true, "bytes=99-100");

        assertEquals(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE, response.getStatusCode());
        assertEquals("bytes */10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
    }
}
