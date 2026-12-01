package com.yeshimin.yeahboot.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.CsQuickReplyEntity;
import com.yeshimin.yeahboot.data.repository.CsQuickReplyRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.MchCsQuickReplyDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MchCsQuickReplyService {

    private final CsQuickReplyRepo csQuickReplyRepo;
    private final PermissionService permissionService;

    public List<CsQuickReplyEntity> list(Long mchId, Long shopId, Integer status) {
        if (shopId != null) {
            permissionService.checkShop(mchId, shopId);
        }
        LambdaQueryWrapper<CsQuickReplyEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CsQuickReplyEntity::getMchId, mchId);
        wrapper.eq(CsQuickReplyEntity::getDeleted, 0);
        wrapper.eq(shopId != null, CsQuickReplyEntity::getShopId, shopId);
        wrapper.eq(status != null, CsQuickReplyEntity::getStatus, status);
        wrapper.orderByAsc(CsQuickReplyEntity::getSort).orderByDesc(CsQuickReplyEntity::getId);
        return csQuickReplyRepo.list(wrapper);
    }

    @Transactional(rollbackFor = Exception.class)
    public CsQuickReplyEntity save(Long mchId, MchCsQuickReplyDto dto) {
        if (dto.getId() != null) {
            throw new BaseException("新增不能指定ID");
        }
        if (dto.getShopId() == null) {
            throw new BaseException("店铺ID不能为空");
        }
        permissionService.checkShop(mchId, dto.getShopId());
        CsQuickReplyEntity entity = new CsQuickReplyEntity();
        entity.setMchId(mchId);
        this.fillEntity(entity, dto);
        csQuickReplyRepo.save(entity);
        return entity;
    }

    @Transactional(rollbackFor = Exception.class)
    public CsQuickReplyEntity update(Long mchId, MchCsQuickReplyDto dto) {
        if (dto.getId() == null) {
            throw new BaseException("ID不能为空");
        }
        CsQuickReplyEntity entity = csQuickReplyRepo.getById(dto.getId());
        if (entity == null) {
            throw new BaseException("快捷回复不存在");
        }
        permissionService.checkMchId(mchId, entity.getMchId());
        permissionService.checkShopId(entity.getShopId(), dto.getShopId());
        Long originalShopId = entity.getShopId();
        // mchId和shopId以数据库记录为准，防止请求体越权改归属。
        this.fillEntity(entity, dto);
        entity.setShopId(originalShopId);
        csQuickReplyRepo.updateById(entity);
        return entity;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long mchId, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BaseException("IDS不能为空");
        }
        List<CsQuickReplyEntity> records = csQuickReplyRepo.listByIds(ids);
        if (records.size() != ids.size()) {
            throw new BaseException("快捷回复不存在");
        }
        for (CsQuickReplyEntity record : records) {
            if (!Objects.equals(mchId, record.getMchId())) {
                throw new BaseException("包含无权限数据");
            }
        }
        csQuickReplyRepo.removeByIds(ids);
    }

    private void fillEntity(CsQuickReplyEntity entity, MchCsQuickReplyDto dto) {
        entity.setShopId(dto.getShopId());
        entity.setContent(dto.getContent().trim());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        entity.setStatus(dto.getStatus());
    }
}
