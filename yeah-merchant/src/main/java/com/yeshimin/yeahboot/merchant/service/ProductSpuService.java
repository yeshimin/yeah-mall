package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yeshimin.yeahboot.common.common.config.mybatis.QueryHelper;
import com.yeshimin.yeahboot.common.common.consts.FulltextTableConsts;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.*;
import com.yeshimin.yeahboot.data.domain.vo.ProductSpecOptVo;
import com.yeshimin.yeahboot.data.domain.vo.ProductSpecVo;
import com.yeshimin.yeahboot.data.repository.*;
import com.yeshimin.yeahboot.merchant.domain.dto.*;
import com.yeshimin.yeahboot.merchant.domain.vo.ProductSpuDetailVo;
import com.yeshimin.yeahboot.merchant.domain.vo.ProductSpuVo;
import com.yeshimin.yeahboot.service.OrderSnapshotStorageService;
import com.yeshimin.yeahboot.storage.StorageManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSpuService {

    private final PermissionService permissionService;

    private final FullTextSearchService fullTextSearchService;

    private final ProductSpuRepo productSpuRepo;
    private final ProductSkuRepo productSkuRepo;
    private final ProductSkuSpecRepo productSkuSpecRepo;
    private final ProductSpecDefRepo productSpecDefRepo;
    private final ProductSpecOptDefRepo productSpecOptDefRepo;
    private final ProductSpecRepo productSpecRepo;
    private final ProductSpecOptRepo productSpecOptRepo;
    private final ProductCategoryRepo productCategoryRepo;
    private final ProductSpuDetailImageRepo productSpuDetailImageRepo;
    private final ProductSpuImageRepo productSpuImageRepo;
    private final OrderItemRepo orderItemRepo;
    private final PointsOrderRepo pointsOrderRepo;
    private final SeckillSpuRepo seckillSpuRepo;
    private final GroupBuySpuRepo groupBuySpuRepo;
    private final FreightTemplateRepo freightTemplateRepo;

    private final StorageManager storageManager;
    private final OrderSnapshotStorageService orderSnapshotStorageService;

    private final ProductVideoValidationService productVideoValidationService;

    @Transactional(rollbackFor = Exception.class)
    public ProductSpuEntity create(Long userId, ProductSpuCreateDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);

        this.checkLeafCategory(dto.getShopId(), dto.getCategoryId());
        // 检查：同一个店铺下，SPU名称不能重复
        if (productSpuRepo.countByShopIdAndName(dto.getShopId(), dto.getName()) > 0) {
            throw new BaseException("同一个店铺下，SPU名称不能重复");
        }

        String videoFileKey = StrUtil.blankToDefault(dto.getVideoFileKey(), "").trim();
        String videoCoverFileKey = StrUtil.blankToDefault(dto.getVideoCoverFileKey(), "").trim();
        if (StrUtil.isBlank(videoFileKey) && StrUtil.isNotBlank(videoCoverFileKey)) {
            throw new BaseException("请先选择商品视频");
        }
        productVideoValidationService.validate(videoFileKey, videoCoverFileKey);

        ProductSpuEntity spu = new ProductSpuEntity();
        spu.setMchId(userId);
        spu.setShopId(dto.getShopId());
        spu.setCategoryId(dto.getCategoryId());
        spu.setName(dto.getName());
        spu.setSubtitle(StrUtil.blankToDefault(dto.getSubtitle(), "").trim());
        spu.setVideoFileKey(videoFileKey);
        spu.setVideoCoverFileKey(videoCoverFileKey);
        Long freightTemplateId = dto.getFreightTemplateId() == null || dto.getFreightTemplateId() == 0L
                ? null : dto.getFreightTemplateId();
        this.checkFreightTemplate(dto.getShopId(), freightTemplateId);
        spu.setFreightTemplateId(freightTemplateId);
        spu.setDetailDesc(dto.getDetailDesc());
        // 新商品完成图片和SKU配置后，再由商家主动上架。
        spu.setIsEnabled(false);
        boolean r = productSpuRepo.save(spu);
        log.debug("spu.save.result：{}", r);

        if (StrUtil.isNotBlank(videoFileKey)) {
            storageManager.markUse(videoFileKey);
        }
        if (StrUtil.isNotBlank(videoCoverFileKey)) {
            storageManager.markUse(videoCoverFileKey);
        }

        // 设置规格
        ProductSpuSpecSetDto specs = new ProductSpuSpecSetDto();
        specs.setMchId(dto.getMchId());
        specs.setShopId(dto.getShopId());
        specs.setSpuId(spu.getId());
        specs.setSpecs(dto.getSpecs());
        this.setSpec(userId, specs);

        // 设置详情描述富文本中的图片为已使用
        if (CollectionUtil.isNotEmpty(dto.getDetailImages())) {
            storageManager.markUse(dto.getDetailImages().toArray(new String[0]));
            productSpuDetailImageRepo.createMany(spu, dto.getDetailImages());
        }

        return spu;
    }

    /**
     * 设置主图：主图已先经通用上传接口取得临时fileKey（isUsed=false），
     * 此处仅在用户确认保存时更新并markUse；未确认的临时key由清理任务到期释放。
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductSpuEntity setMainImage(Long userId, ProductSpuMainImageSetDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);
        ProductSpuEntity entity = permissionService.getSpu(dto.getShopId(), dto.getSpuId());

        String newKey = dto.getMainImage();
        // 按需释放旧图片
        if (StrUtil.isNotBlank(entity.getMainImage()) && !entity.getMainImage().equals(newKey)) {
            orderSnapshotStorageService.releaseIfUnreferenced(entity.getMainImage());
        }

        // 更新记录
        entity.setMainImage(newKey);
        boolean r = entity.updateById();
        log.info("productSpu.setMainImage.result: {}", r);

        // 保存成功后才标记使用
        storageManager.markUse(newKey);

        return entity;
    }

    /**
     * 查询
     */
    public IPage<ProductSpuVo> query(IPage<ProductSpuEntity> page, Long userId, ProductSpuQueryDto query) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, query);

        Long categoryId = query.getCategoryId();
        query.setCategoryId(null);
        LambdaQueryWrapper<ProductSpuEntity> wrapper = QueryHelper.getQueryWrapper(query);
        if (categoryId != null) {
            ProductCategoryEntity category = productCategoryRepo.findOneById(categoryId);
            if (category == null || !Objects.equals(category.getShopId(), query.getShopId())) {
                throw new BaseException("商品分类未找到");
            }
            if (Objects.equals(category.getLevel(), 1)) {
                List<Long> childIds = productCategoryRepo.findListByParentId(categoryId).stream()
                        .map(ProductCategoryEntity::getId).collect(Collectors.toList());
                if (childIds.isEmpty()) {
                    wrapper.eq(ProductSpuEntity::getCategoryId, categoryId);
                } else {
                    wrapper.in(ProductSpuEntity::getCategoryId, childIds);
                }
            } else {
                wrapper.eq(ProductSpuEntity::getCategoryId, categoryId);
            }
        }
        wrapper.orderByDesc(ProductSpuEntity::getCreateTime, ProductSpuEntity::getId);
        IPage<ProductSpuEntity> pageResult = productSpuRepo.page(page, wrapper);

        // 查询分类信息
        Set<Long> categoryIds =
                pageResult.getRecords().stream().map(ProductSpuEntity::getCategoryId).collect(Collectors.toSet());
        Map<Long, ProductCategoryEntity> mapCategory = productCategoryRepo.findListByIds(categoryIds)
                .stream().collect(Collectors.toMap(ProductCategoryEntity::getId, productCategory -> productCategory));

        return pageResult.convert(e -> {
            ProductSpuVo vo = BeanUtil.copyProperties(e, ProductSpuVo.class);
            Optional.ofNullable(mapCategory.get(e.getCategoryId())).ifPresent(category -> {
                vo.setCategoryName(category.getName());
            });
            return vo;
        });
    }

    /**
     * 详情
     */
    public ProductSpuDetailVo detail(Long userId, Long id) {
        ProductSpuEntity entity = productSpuRepo.getOneById(id);

        // 检查权限
        permissionService.checkMchId(userId, entity.getMchId());

        ProductSpuDetailVo vo = BeanUtil.copyProperties(entity, ProductSpuDetailVo.class);

        // 分类信息
        Optional.ofNullable(productCategoryRepo.findOneById(entity.getCategoryId())).ifPresent(category -> {
            vo.setCategoryName(category.getName());
        });

        // 查询规格配置信息
        List<ProductSpecVo> specs = this.querySpec(userId, entity);
        vo.setSpecs(specs);

        // 查询详情描述富文本中的图片集合
        List<String> detailImages = productSpuDetailImageRepo.findImageUrlListBySpuId(entity.getId());
        vo.setDetailImages(detailImages);

        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean update(Long userId, ProductSpuUpdateDto dto) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);

        ProductSpuEntity old = permissionService.getSpu(dto.getShopId(), dto.getId());

        // 检查：商品只能挂载到当前店铺的二级分类。
        if (dto.getCategoryId() != null) {
            if (dto.getCategoryId() <= 0) {
                throw new BaseException("商品分类ID必须大于0");
            }
            if (!Objects.equals(dto.getCategoryId(), old.getCategoryId())) {
                this.checkLeafCategory(dto.getShopId(), dto.getCategoryId());
            }
        }
        // 检查：同一个店铺下，SPU名称不能重复。
        if (dto.getName() != null) {
            if (StrUtil.isBlank(dto.getName())) {
                throw new BaseException("商品名称不能为空");
            }
            if (!Objects.equals(old.getName(), dto.getName())
                    && productSpuRepo.countByShopIdAndName(dto.getShopId(), dto.getName()) > 0) {
                throw new BaseException("同一个店铺下，SPU名称不能重复");
            }
        }
        this.checkSpecItems(dto.getSpecs());
        if (dto.getSubtitle() != null && dto.getSubtitle().length() > 128) {
            throw new BaseException("商品副标题不能超过128个字符");
        }

        String oldVideoFileKey = old.getVideoFileKey();
        String oldVideoCoverFileKey = old.getVideoCoverFileKey();
        String videoFileKey = dto.getVideoFileKey() == null
                ? oldVideoFileKey : dto.getVideoFileKey().trim();
        String videoCoverFileKey = dto.getVideoCoverFileKey() == null
                ? oldVideoCoverFileKey : dto.getVideoCoverFileKey().trim();
        // 仅在明确修改媒体时校验组合；null 保留的字段不能被隐式改写。
        if ((dto.getVideoFileKey() != null || dto.getVideoCoverFileKey() != null)
                && StrUtil.isBlank(videoFileKey) && StrUtil.isNotBlank(videoCoverFileKey)) {
            throw new BaseException("请先选择商品视频");
        }
        if (!Objects.equals(videoFileKey, oldVideoFileKey)
                || !Objects.equals(videoCoverFileKey, oldVideoCoverFileKey)) {
            productVideoValidationService.validate(videoFileKey, videoCoverFileKey);
        }

        // null 表示保留原值；subtitle 仅做既有 trim，空字符串也必须写回。
        if (dto.getCategoryId() != null) {
            old.setCategoryId(dto.getCategoryId());
        }
        if (dto.getName() != null) {
            old.setName(dto.getName());
        }
        if (dto.getSubtitle() != null) {
            old.setSubtitle(dto.getSubtitle().trim());
        }
        if (dto.getDetailDesc() != null) {
            old.setDetailDesc(dto.getDetailDesc());
        }
        if (dto.getFreightTemplateId() != null) {
            Long freightTemplateId = dto.getFreightTemplateId() == 0L
                    ? null : dto.getFreightTemplateId();
            this.checkFreightTemplate(old.getShopId(), freightTemplateId);
            old.setFreightTemplateId(freightTemplateId);
        }
        boolean videoChanged = !Objects.equals(videoFileKey, oldVideoFileKey);
        boolean coverChanged = !Objects.equals(videoCoverFileKey, oldVideoCoverFileKey);
        old.setVideoFileKey(videoFileKey);
        old.setVideoCoverFileKey(videoCoverFileKey);
        boolean r = productSpuRepo.updateById(old);
        log.debug("update.result：{}", r);

        if (videoChanged) {
            storageManager.unmarkUse(oldVideoFileKey);
            if (StrUtil.isNotBlank(videoFileKey)) {
                storageManager.markUse(videoFileKey);
            }
        }
        if (coverChanged) {
            storageManager.unmarkUse(oldVideoCoverFileKey);
            if (StrUtil.isNotBlank(videoCoverFileKey)) {
                storageManager.markUse(videoCoverFileKey);
            }
        }

        // null 表示保留规格，空列表表示明确清空；仍由 setSpec 校验规格及选项权限。
        if (dto.getSpecs() != null) {
            ProductSpuSpecSetDto specs = new ProductSpuSpecSetDto();
            specs.setMchId(dto.getMchId());
            specs.setShopId(dto.getShopId());
            specs.setSpuId(old.getId());
            specs.setSpecs(dto.getSpecs());
            this.setSpec(userId, specs);
        }

        // null 表示未修改详情图，空数组表示明确清空。
        if (dto.getDetailImages() != null) {
            // unmarkUse
            List<ProductSpuDetailImageEntity> oldDetailImagesEntity =
                    productSpuDetailImageRepo.findListBySpuId(old.getId());
            List<String> detailImages = productSpuDetailImageRepo.findImageUrlListBySpuId(old.getId());
            storageManager.unmarkUse(detailImages.toArray(new String[0]));
            productSpuDetailImageRepo.removeByIds(oldDetailImagesEntity);
            // markUse
            storageManager.markUse(dto.getDetailImages().toArray(new String[0]));
            productSpuDetailImageRepo.createMany(old, dto.getDetailImages());
        }

        if (Boolean.TRUE.equals(old.getIsEnabled())) {
            List<String> skuNames = this.getSkuNames(old.getId());
            List<String> skuSpecs = this.getSkuSpecs(old.getId());
            fullTextSearchService.syncProduct(old, skuNames, skuSpecs, true);
        }

        return r;
    }

    /**
     * 更新商品上下架状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long userId, ProductSpuUpdateStatusDto dto) {
        permissionService.checkMchAndShop(userId, dto);
        ProductSpuEntity spu = permissionService.getSpu(dto.getShopId(), dto.getId());

        if (Boolean.TRUE.equals(dto.getIsEnabled())) {
            this.checkLeafCategory(spu.getShopId(), spu.getCategoryId());
            if (StrUtil.isBlank(spu.getMainImage())) {
                throw new BaseException("请先设置商品主图");
            }
            if (productSkuRepo.findListBySpuId(spu.getId()).isEmpty()) {
                throw new BaseException("请先配置商品SKU");
            }
        }

        spu.setIsEnabled(dto.getIsEnabled());
        spu.updateById();
        if (Boolean.TRUE.equals(dto.getIsEnabled())) {
            fullTextSearchService.syncProduct(spu, this.getSkuNames(spu.getId()), this.getSkuSpecs(spu.getId()), true);
        } else {
            fullTextSearchService.deleteIndexAfterCommit(FulltextTableConsts.PRODUCT, spu.getId());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Collection<Long> ids) {
        // 检查权限
        if (productSpuRepo.countByIdsAndNotMchId(userId, ids) > 0) {
            throw new BaseException("包含无权限数据");
        }
        List<ProductSpuEntity> spus = productSpuRepo.listByIds(ids);
        if (spus.size() != new HashSet<>(ids).size()) {
            throw new BaseException("部分商品不存在");
        }
        List<Long> skuIds = productSkuRepo.lambdaQuery()
                .select(ProductSkuEntity::getId)
                .in(ProductSkuEntity::getSpuId, ids)
                .list().stream().map(ProductSkuEntity::getId).collect(Collectors.toList());
        if (productSkuRepo.lambdaQuery().in(ProductSkuEntity::getSpuId, ids)
                .gt(ProductSkuEntity::getLockedStock, 0).count() > 0
                || (!skuIds.isEmpty() && orderItemRepo.lambdaQuery()
                        .in(OrderItemEntity::getSkuId, skuIds).count() > 0)
                || pointsOrderRepo.lambdaQuery().in(PointsOrderEntity::getSpuId, ids).count() > 0
                || seckillSpuRepo.lambdaQuery().in(SeckillSpuEntity::getSpuId, ids).count() > 0
                || groupBuySpuRepo.lambdaQuery().in(GroupBuySpuEntity::getSpuId, ids).count() > 0) {
            throw new BaseException("商品已有订单、活动或锁定库存，不能删除；请下架商品");
        }

        // 删除sku规格配置
        productSkuSpecRepo.deleteBySpuIds(ids);
        // 删除sku
        productSkuRepo.deleteBySpuIds(ids);
        // 删除spu规格配置
        productSpecRepo.deleteBySpuIds(ids);
        productSpecOptRepo.deleteBySpuIds(ids);

        // 释放并删除相关图片：主图、轮播图、详情描述图片
        for (Long id : ids) {
            ProductSpuEntity spu = productSpuRepo.getOneById(id);

            // 主图 释放
            orderSnapshotStorageService.releaseIfUnreferenced(spu.getMainImage());
            storageManager.unmarkUse(spu.getVideoFileKey());
            storageManager.unmarkUse(spu.getVideoCoverFileKey());

            // 轮播图 释放+删除
            List<ProductSpuImageEntity> listSpuImage = productSpuImageRepo.findListBySpuId(id);
            List<String> spuImageUrls =
                    listSpuImage.stream().map(ProductSpuImageEntity::getImageUrl).collect(Collectors.toList());
            storageManager.unmarkUse(spuImageUrls.toArray(new String[0]));
            productSpuImageRepo.removeByIds(listSpuImage);

            // 详情描述图片 释放+删除
            List<ProductSpuDetailImageEntity> listSpuDetailImage = productSpuDetailImageRepo.findListBySpuId(id);
            List<String> spuDetailImageUrls =
                    listSpuDetailImage.stream().map(ProductSpuDetailImageEntity::getImageUrl).collect(Collectors.toList());
            storageManager.unmarkUse(spuDetailImageUrls.toArray(new String[0]));
        }

        // 删除spu
        productSpuRepo.removeByIds(ids);

        for (Long id : ids) {
            // 删除全文索引
            fullTextSearchService.deleteIndexAfterCommit(FulltextTableConsts.PRODUCT, id);
        }
    }

    /**
     * 校验商品分类为当前店铺的二级分类
     */
    private void checkLeafCategory(Long shopId, Long categoryId) {
        ProductCategoryEntity category = productCategoryRepo.findOneById(categoryId);
        if (category == null || !Objects.equals(category.getShopId(), shopId)) {
            throw new BaseException("商品分类未找到");
        }
        if (!Objects.equals(category.getLevel(), 2) || productCategoryRepo.countByParentId(category.getId()) > 0) {
            throw new BaseException("商品只能挂载到二级分类");
        }
    }

    /**
     * 校验待更新的规格项，避免空列表以外的非法结构在保存阶段产生空指针或数据库异常。
     */
    private void checkSpecItems(List<SpecOptDto> specs) {
        if (specs == null) {
            return;
        }
        Set<Long> specIds = new HashSet<>();
        for (SpecOptDto spec : specs) {
            if (spec == null || spec.getSpecId() == null || spec.getSpecId() <= 0) {
                throw new BaseException("商品规格ID不能为空且必须大于0");
            }
            if (!specIds.add(spec.getSpecId())) {
                throw new BaseException("商品规格ID不能重复");
            }
            if (spec.getOptIds() == null || spec.getOptIds().isEmpty()) {
                throw new BaseException("规格选项ID集合不能为空");
            }
            Set<Long> optIds = new HashSet<>();
            for (Long optId : spec.getOptIds()) {
                if (optId == null || optId <= 0) {
                    throw new BaseException("规格选项ID不能为空且必须大于0");
                }
                if (!optIds.add(optId)) {
                    throw new BaseException("规格选项ID不能重复");
                }
            }
        }
    }

    /**
     * 设置商品spu规格
     */
    @Transactional(rollbackFor = Exception.class)
    public void setSpec(Long userId, ProductSpuSpecSetDto dto) {
        if (dto.getSpecs() == null) {
            dto.setSpecs(new ArrayList<>());
        }

        // 权限检查和控制
        permissionService.checkMchAndShop(userId, dto);

        // 检查spu权限
        permissionService.checkSpu(dto.getShopId(), dto.getSpuId());

        // 检查规格ID和选项ID权限
        List<Long> specIds = dto.getSpecs().stream().map(SpecOptDto::getSpecId).collect(Collectors.toList());
        List<Long> optIds = dto.getSpecs().stream().map(SpecOptDto::getOptIds).flatMap(Collection::stream).collect(Collectors.toList());
        // 检查规格
        if (specIds.size() != productSpecDefRepo.countByIdsAndShopId(specIds, dto.getShopId())) {
            throw new BaseException("包含无权限的规格ID");
        }
        // 检查选项
        List<ProductSpecOptDefEntity> listOpt = productSpecOptDefRepo.findListByIdsAndShopId(optIds, dto.getShopId());
        // listOpt -> map<optId, specId>
        Map<Long, Long> mapOpt = listOpt.stream().collect(
                Collectors.toMap(ProductSpecOptDefEntity::getId, ProductSpecOptDefEntity::getSpecId));

        // 待添加数据
        List<ProductSpecEntity> listProductSpec = new ArrayList<>();
        List<ProductSpecOptEntity> listProductSpecOpt = new ArrayList<>();

        // 检查规格下选项ID是否引用到其他规格ID
        int specIdx = 0;
        for (SpecOptDto specOptDto : dto.getSpecs()) {
            // add spec
            ProductSpecEntity productSpec = new ProductSpecEntity();
            productSpec.setMchId(userId);
            productSpec.setShopId(dto.getShopId());
            productSpec.setSpuId(dto.getSpuId());
            productSpec.setSpecId(specOptDto.getSpecId());
            productSpec.setSort(++specIdx);
            listProductSpec.add(productSpec);

            int optIdx = 0;
            for (Long optId : specOptDto.getOptIds()) {
                Long specId = mapOpt.get(optId);
                if (!Objects.equals(specId, specOptDto.getSpecId())) {
                    throw new BaseException(String.format("规格[%s]不可引用其他规格[%s]下的选项[%s]",
                            specId, specOptDto.getSpecId(), optId));
                }

                // add opt
                ProductSpecOptEntity productSpecOpt = new ProductSpecOptEntity();
                productSpecOpt.setMchId(userId);
                productSpecOpt.setShopId(dto.getShopId());
                productSpecOpt.setSpuId(dto.getSpuId());
                productSpecOpt.setSpecId(specOptDto.getSpecId());
                productSpecOpt.setOptId(optId);
                productSpecOpt.setSort(++optIdx);
                listProductSpecOpt.add(productSpecOpt);
            }
        }

        // 全量操作，先删除再添加
        productSpecRepo.deleteBySpuId(dto.getSpuId());
        productSpecOptRepo.deleteBySpuId(dto.getSpuId());

        productSpecRepo.saveBatch(listProductSpec);
        productSpecOptRepo.saveBatch(listProductSpecOpt);
    }

    /**
     * 查询商品spu规格
     */
    private List<ProductSpecVo> querySpec(Long userId, ProductSpuEntity spu) {
        ProductSpuSpecQueryDto specQuery = new ProductSpuSpecQueryDto();
        specQuery.setMchId(spu.getMchId());
        specQuery.setShopId(spu.getShopId());
        specQuery.setSpuId(spu.getId());
        return this.querySpec(userId, specQuery);
    }

    /**
     * 查询商品spu规格
     */
    public List<ProductSpecVo> querySpec(Long userId, ProductSpuSpecQueryDto query) {
        // 权限检查和控制
        permissionService.checkMchAndShop(userId, query);

        // 检查spu权限
        permissionService.checkSpu(query.getShopId(), query.getSpuId());

        // 查询规格
        List<ProductSpecEntity> listProductSpec = productSpecRepo.findListBySpuId(query.getSpuId());
        Map<Long, Integer> mapSpecSort = listProductSpec.stream()
                .collect(Collectors.toMap(ProductSpecEntity::getSpecId, ProductSpecEntity::getSort));
        List<Long> specIds = listProductSpec.stream().map(ProductSpecEntity::getSpecId).collect(Collectors.toList());
        List<ProductSpecDefEntity> listSpec = productSpecDefRepo.findListByIds(specIds);
        // 查询选项
        List<ProductSpecOptEntity> listProductSpecOpt = productSpecOptRepo.findListBySpuId(query.getSpuId());
        Map<Long, Integer> mapOptSort = listProductSpecOpt.stream()
                .collect(Collectors.toMap(ProductSpecOptEntity::getOptId, ProductSpecOptEntity::getSort));
        List<Long> optIds = listProductSpecOpt.stream()
                .map(ProductSpecOptEntity::getOptId).collect(Collectors.toList());
        List<ProductSpecOptDefEntity> listOpt = productSpecOptDefRepo.findListByIds(optIds);
        Map<Long, List<ProductSpecOptDefEntity>> mapListOpt =
                listOpt.stream().collect(Collectors.groupingBy(ProductSpecOptDefEntity::getSpecId));

        return listSpec.stream().map(spec -> {
            // 规格
            ProductSpecVo specVo = new ProductSpecVo();
            specVo.setSpecId(spec.getId());
            specVo.setSpecName(spec.getSpecName());
            specVo.setSort(mapSpecSort.get(spec.getId()));

            // 选项
            List<ProductSpecOptVo> listOptVo = mapListOpt.getOrDefault(spec.getId(), new ArrayList<>())
                    .stream().map(opt -> {
                        ProductSpecOptVo optVo = new ProductSpecOptVo();
                        optVo.setSpecId(spec.getId());
                        optVo.setSpecName(spec.getSpecName());
                        optVo.setOptId(opt.getId());
                        optVo.setOptName(opt.getOptName());
                        optVo.setSort(mapOptSort.get(opt.getId()));
                        return optVo;
                    }).sorted(Comparator.comparing(ProductSpecOptVo::getSort)).collect(Collectors.toList());
            specVo.setOpts(listOptVo);

            return specVo;
        }).sorted(Comparator.comparing(ProductSpecVo::getSort)).collect(Collectors.toList());
    }

    // ================================================================================

    /**
     * getSkuNames
     */
    private List<String> getSkuNames(Long spuId) {
        return productSkuRepo.findListBySpuId(spuId).stream()
                .map(ProductSkuEntity::getName)
                .collect(Collectors.toList());
    }

    /**
     * getSkuSpecs
     */
    private List<String> getSkuSpecs(Long spuId) {
        List<Long> optIds = productSkuSpecRepo.findListBySpuId(spuId)
                .stream().map(ProductSkuSpecEntity::getOptId).collect(Collectors.toList());
        return productSpecOptDefRepo.findListByIds(optIds)
                .stream().map(ProductSpecOptDefEntity::getOptName).collect(Collectors.toList());
    }

    private void checkFreightTemplate(Long shopId, Long freightTemplateId) {
        if (freightTemplateId == null) {
            return;
        }
        if (freightTemplateRepo.findEnabledByIdAndShopId(freightTemplateId, shopId) == null) {
            throw new BaseException("运费模板不存在或未启用");
        }
    }
}
