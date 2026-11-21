package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.base.BaseService;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuImageEntity;
import com.yeshimin.yeahboot.data.repository.ProductSpuImageRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.ProductSpuImageCreateDto;
import com.yeshimin.yeahboot.merchant.domain.dto.ProductSpuImageUpdateDto;
import com.yeshimin.yeahboot.storage.StorageManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSpuImageService extends BaseService {

    private final PermissionService permissionService;

    private final ProductSpuImageRepo productSpuImageRepo;

    private final StorageManager storageManager;

    /**
     * 创建：图片已先经通用上传接口取得临时fileKey（isUsed=false），
     * 此处仅在用户确认保存时落库并markUse；未确认的临时key由清理任务到期释放。
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductSpuImageEntity create(Long userId, ProductSpuImageCreateDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);
        permissionService.checkSpu(dto.getShopId(), dto.getSpuId());

        // 添加记录
        ProductSpuImageEntity entity = new ProductSpuImageEntity();
        entity.setMchId(dto.getMchId());
        entity.setShopId(dto.getShopId());
        entity.setSpuId(dto.getSpuId());
        entity.setImageUrl(dto.getImageUrl());
        boolean r = entity.insert();
        log.info("productSpuImage.create.result: {}", r);

        // 保存成功后才标记使用
        storageManager.markUse(dto.getImageUrl());

        return entity;
    }

    /**
     * 更新：更换图片时释放旧key、标记新key；新key同样来自确认前的临时上传。
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductSpuImageEntity update(Long userId, ProductSpuImageUpdateDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);

        // 查询
        ProductSpuImageEntity entity = productSpuImageRepo.getOneById(dto.getId());

        String newKey = dto.getImageUrl();
        if (StrUtil.isNotBlank(newKey) && !newKey.equals(entity.getImageUrl())) {
            // 按需释放旧图片
            if (StrUtil.isNotBlank(entity.getImageUrl())) {
                storageManager.unmarkUse(entity.getImageUrl());
            }
            // 设置新的值并标记使用
            entity.setImageUrl(newKey);
            storageManager.markUse(newKey);
        }

        // 更新记录
        boolean r = entity.updateById();
        log.info("productSpuImage.update.result: {}", r);

        return entity;
    }

    /**
     * 删除
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long userId, Collection<Long> ids) {
        // 批量检查：数据权限
        if (productSpuImageRepo.countByIdsAndNotMchId(userId, ids) > 0) {
            throw new BaseException("包含无权限数据");
        }

        // 查询
        List<ProductSpuImageEntity> listEntity = productSpuImageRepo.findListByIds(ids);
        for (ProductSpuImageEntity entity : listEntity) {
            // 删除文件
            storageManager.delete(entity.getImageUrl());
        }

        return productSpuImageRepo.removeByIds(ids);
    }
}