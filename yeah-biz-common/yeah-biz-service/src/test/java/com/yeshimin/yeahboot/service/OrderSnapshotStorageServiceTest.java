package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.OrderItemRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.PointsOrderRepo;
import com.yeshimin.yeahboot.storage.StorageManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderSnapshotStorageServiceTest {

    @Mock
    private StorageManager storageManager;
    @Mock
    private OrderItemRepo orderItemRepo;
    @Mock
    private OrderRepo orderRepo;
    @Mock
    private PointsOrderRepo pointsOrderRepo;
    @InjectMocks
    private OrderSnapshotStorageService service;

    @Test
    void copyForOrderCreatesIndependentUsedRecord() {
        SysStorageEntity copied = new SysStorageEntity();
        copied.setFileKey("order-image-key");
        when(storageManager.copy("product-image-key", null, null, true)).thenReturn(copied);

        assertEquals("order-image-key", service.copyForOrder("product-image-key"));
        verify(storageManager).copy("product-image-key", null, null, true);
    }

    @Test
    void copyForOrderDeletesCopiedObjectWhenTransactionRollsBack() {
        SysStorageEntity copied = new SysStorageEntity();
        copied.setFileKey("order-image-key");
        when(storageManager.copy("product-image-key", null, null, true)).thenReturn(copied);
        new TransactionTemplate(newTransactionManager()).execute(status -> {
            service.copyForOrder("product-image-key");
            status.setRollbackOnly();
            return null;
        });

        verify(storageManager).deleteCopiedFileQuietly(copied);
    }

    @Test
    void copyForOrderKeepsCopiedObjectWhenTransactionCommits() {
        SysStorageEntity copied = new SysStorageEntity();
        copied.setFileKey("order-image-key");
        when(storageManager.copy("product-image-key", null, null, true)).thenReturn(copied);

        new TransactionTemplate(newTransactionManager())
                .execute(status -> service.copyForOrder("product-image-key"));

        verify(storageManager, never()).deleteCopiedFileQuietly(any());
    }

    @Test
    void copyForOrderKeepsMissingImageEmpty() {
        assertNull(service.copyForOrder(null));
        assertNull(service.copyForOrder(" "));
        verifyNoInteractions(storageManager);
    }

    @Test
    void releaseKeepsEveryOrderSnapshotReferenceAndFreesOnlyUnreferencedKeys() {
        when(orderItemRepo.findReferencedSpuMainImages(any())).thenReturn(Collections.singletonList("product-key"));
        when(orderRepo.findReferencedMemberAvatars(any())).thenReturn(Collections.singletonList("avatar-key"));
        when(pointsOrderRepo.findReferencedProductImages(any())).thenReturn(Collections.singletonList("points-key"));

        service.releaseIfUnreferenced("product-key", "avatar-key", "points-key", "free-key", "free-key", "");

        verify(storageManager).unmarkUse("free-key");
        verify(storageManager, never()).unmarkUse("product-key", "avatar-key", "points-key");
    }

    @Test
    void releaseDoesNothingWhenAllKeysAreReferenced() {
        when(orderItemRepo.findReferencedSpuMainImages(any())).thenReturn(Collections.singletonList("product-key"));
        when(orderRepo.findReferencedMemberAvatars(any())).thenReturn(Collections.emptyList());
        when(pointsOrderRepo.findReferencedProductImages(any())).thenReturn(Collections.emptyList());

        service.releaseIfUnreferenced("product-key");

        verify(storageManager, never()).unmarkUse(any(String[].class));
    }

    private AbstractPlatformTransactionManager newTransactionManager() {
        return new AbstractPlatformTransactionManager() {
            @Override
            protected Object doGetTransaction() {
                return new Object();
            }

            @Override
            protected void doBegin(Object transaction, TransactionDefinition definition) {
            }

            @Override
            protected void doCommit(DefaultTransactionStatus status) {
            }

            @Override
            protected void doRollback(DefaultTransactionStatus status) {
            }
        };
    }
}
