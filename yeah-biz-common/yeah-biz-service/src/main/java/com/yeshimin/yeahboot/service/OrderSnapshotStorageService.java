package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.OrderItemRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.PointsOrderRepo;
import com.yeshimin.yeahboot.storage.StorageManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderSnapshotStorageService {

    private final StorageManager storageManager;
    private final OrderItemRepo orderItemRepo;
    private final OrderRepo orderRepo;
    private final PointsOrderRepo pointsOrderRepo;

    public String copyForOrder(String sourceFileKey) {
        if (StrUtil.isBlank(sourceFileKey)) {
            return null;
        }
        SysStorageEntity copied = storageManager.copy(sourceFileKey, null, null, true);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        storageManager.deleteCopiedFileQuietly(copied);
                    }
                }
            });
        }
        return copied.getFileKey();
    }

    public void releaseIfUnreferenced(String... fileKeys) {
        Set<String> keys = new LinkedHashSet<>();
        for (String fileKey : fileKeys) {
            if (StrUtil.isNotBlank(fileKey)) {
                keys.add(fileKey);
            }
        }
        if (keys.isEmpty()) {
            return;
        }

        Set<String> referenced = new LinkedHashSet<>();
        referenced.addAll(orderItemRepo.findReferencedSpuMainImages(keys));
        referenced.addAll(orderRepo.findReferencedMemberAvatars(keys));
        referenced.addAll(pointsOrderRepo.findReferencedProductImages(keys));
        keys.removeAll(referenced);
        if (!keys.isEmpty()) {
            storageManager.unmarkUse(keys.toArray(new String[0]));
        }
    }
}
