package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.GroupBuyActivityStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.GroupBuyOrderStatusEnum;
import com.yeshimin.yeahboot.data.domain.dto.GroupBuyApplyQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.GroupBuyOrderQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.GroupBuySpuQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyActivityEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyApplyEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyGroupEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyOrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySpuEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyApplyDetailVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyApplyVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyGroupDetailVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyGroupMemberVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyGroupOverviewVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyOrderVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuyProductDetailVo;
import com.yeshimin.yeahboot.data.domain.vo.GroupBuySpuVo;
import com.yeshimin.yeahboot.data.repository.GroupBuyActivityRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuyApplyRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuyGroupRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuyOrderRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuySkuRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuySpuRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.service.GroupBuyImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 商家拼团查询服务
 */
@Service
@RequiredArgsConstructor
public class MchGroupBuyService {

    /**
     * 计入成交与销量的订单状态：已支付及后续退款链路状态。
     */
    private static final Set<String> PAID_ORDER_STATUSES = new HashSet<>(Arrays.asList(
            GroupBuyOrderStatusEnum.PAID.getValue(),
            GroupBuyOrderStatusEnum.REFUNDING.getValue(),
            GroupBuyOrderStatusEnum.REFUNDED.getValue(),
            GroupBuyOrderStatusEnum.REFUND_FAILED.getValue()));

    private final GroupBuyApplyRepo groupBuyApplyRepo;
    private final GroupBuySpuRepo groupBuySpuRepo;
    private final GroupBuySkuRepo groupBuySkuRepo;
    private final GroupBuyActivityRepo groupBuyActivityRepo;
    private final GroupBuyGroupRepo groupBuyGroupRepo;
    private final GroupBuyOrderRepo groupBuyOrderRepo;
    private final ShopRepo shopRepo;
    private final MemberRepo memberRepo;
    private final OrderRepo orderRepo;
    private final GroupBuyImageService groupBuyImageService;
    private final PermissionService permissionService;

    /**
     * 查询商家报名记录
     */
    public IPage<GroupBuyApplyVo> queryApply(Long mchId, Long shopId, Page<GroupBuyApplyEntity> page,
                                             GroupBuyApplyQueryDto query) {
        permissionService.checkShop(mchId, shopId);
        // 查询必须同时锁定商户和当前店铺，防止多店铺商家串看报名记录。
        LambdaQueryWrapper<GroupBuyApplyEntity> wrapper = new LambdaQueryWrapper<GroupBuyApplyEntity>()
                        .eq(GroupBuyApplyEntity::getMchId, mchId)
                        .eq(GroupBuyApplyEntity::getShopId, shopId)
                        .eq(query.getActivityId() != null, GroupBuyApplyEntity::getActivityId, query.getActivityId())
                        .eq(query.getAuditStatus() != null, GroupBuyApplyEntity::getAuditStatus, query.getAuditStatus())
                        .orderByDesc(GroupBuyApplyEntity::getCreateTime, GroupBuyApplyEntity::getId);
        if (StrUtil.isNotBlank(query.getActivityName())) {
            // 活动名称不在报名表中，先转换为活动ID集合再应用到报名查询。
            List<Long> activityIds = groupBuyActivityRepo.lambdaQuery()
                    .like(GroupBuyActivityEntity::getName, query.getActivityName())
                    .list().stream().map(GroupBuyActivityEntity::getId).collect(Collectors.toList());
            if (activityIds.isEmpty()) {
                return new Page<GroupBuyApplyVo>(page.getCurrent(), page.getSize(), 0);
            }
            wrapper.in(GroupBuyApplyEntity::getActivityId, activityIds);
        }
        if (StrUtil.isNotBlank(query.getProductName())) {
            // 商品名称筛选同样先限定当前商户和店铺，再取得拼团SPU集合。
            List<Long> groupBuySpuIds = groupBuySpuRepo.lambdaQuery()
                    .eq(GroupBuySpuEntity::getMchId, mchId)
                    .eq(GroupBuySpuEntity::getShopId, shopId)
                    .like(GroupBuySpuEntity::getName, query.getProductName())
                    .list().stream().map(GroupBuySpuEntity::getId).collect(Collectors.toList());
            if (groupBuySpuIds.isEmpty()) {
                return new Page<GroupBuyApplyVo>(page.getCurrent(), page.getSize(), 0);
            }
            wrapper.in(GroupBuyApplyEntity::getGroupBuySpuId, groupBuySpuIds);
        }
        return wrapApplyPage(groupBuyApplyRepo.page(page, wrapper));
    }

    /**
     * 查询商家拼团商品
     */
    public IPage<GroupBuySpuVo> queryProduct(Long mchId, Long shopId, Page<GroupBuySpuEntity> page,
                                              GroupBuySpuQueryDto query) {
        permissionService.checkShop(mchId, shopId);
        // 商品查询以当前店铺为边界，活动和审核状态只在该边界内筛选。
        return wrapSpuPage(groupBuySpuRepo.page(page, new LambdaQueryWrapper<GroupBuySpuEntity>()
                        .eq(GroupBuySpuEntity::getMchId, mchId)
                        .eq(GroupBuySpuEntity::getShopId, shopId)
                        .eq(query.getActivityId() != null, GroupBuySpuEntity::getActivityId, query.getActivityId())
                        .eq(query.getAuditStatus() != null, GroupBuySpuEntity::getAuditStatus, query.getAuditStatus())
                        .like(StrUtil.isNotBlank(query.getName()), GroupBuySpuEntity::getName, query.getName())
                        .orderByDesc(GroupBuySpuEntity::getCreateTime, GroupBuySpuEntity::getId)));
    }

    /**
     * 查询商家拼团订单
     */
    public IPage<GroupBuyOrderVo> queryOrder(Long mchId, Long shopId, Page<GroupBuyOrderEntity> page,
                                              GroupBuyOrderQueryDto query) {
        permissionService.checkShop(mchId, shopId);
        // 参与订单、团和商品都按当前店铺隔离，避免通过团状态筛选泄露其他店铺数据。
        LambdaQueryWrapper<GroupBuyOrderEntity> wrapper = new LambdaQueryWrapper<GroupBuyOrderEntity>()
                        .eq(GroupBuyOrderEntity::getMchId, mchId)
                        .eq(GroupBuyOrderEntity::getShopId, shopId)
                        .like(StrUtil.isNotBlank(query.getOrderNo()), GroupBuyOrderEntity::getOrderNo, query.getOrderNo())
                        .eq(StrUtil.isNotBlank(query.getStatus()), GroupBuyOrderEntity::getStatus, query.getStatus())
                        .orderByDesc(GroupBuyOrderEntity::getCreateTime, GroupBuyOrderEntity::getId);
        if (StrUtil.isNotBlank(query.getGroupStatus())) {
            // 团状态属于团表，先查本店铺匹配团，再过滤参与订单。
            List<Long> groupIds = groupBuyGroupRepo.lambdaQuery()
                    .eq(GroupBuyGroupEntity::getMchId, mchId)
                    .eq(GroupBuyGroupEntity::getShopId, shopId)
                    .eq(GroupBuyGroupEntity::getStatus, query.getGroupStatus())
                    .list().stream().map(GroupBuyGroupEntity::getId).collect(Collectors.toList());
            if (groupIds.isEmpty()) {
                return new Page<GroupBuyOrderVo>(page.getCurrent(), page.getSize(), 0);
            }
            wrapper.in(GroupBuyOrderEntity::getGroupId, groupIds);
        }
        return wrapOrderPage(groupBuyOrderRepo.page(page, wrapper));
    }

    /**
     * 查询当前店铺在指定活动下的团概览。
     */
    public IPage<GroupBuyGroupOverviewVo> queryGroup(Long mchId, Long shopId, Page<GroupBuyGroupEntity> page,
                                                      Long activityId) {
        permissionService.checkShop(mchId, shopId);
        // 团概览既按活动筛选，也按商户和店铺限制，供商家活动列表查看当前拼团情况。
        IPage<GroupBuyGroupEntity> groupPage = groupBuyGroupRepo.page(page,
                new LambdaQueryWrapper<GroupBuyGroupEntity>()
                        .eq(GroupBuyGroupEntity::getActivityId, activityId)
                        .eq(GroupBuyGroupEntity::getMchId, mchId)
                        .eq(GroupBuyGroupEntity::getShopId, shopId)
                        .orderByDesc(GroupBuyGroupEntity::getCreateTime, GroupBuyGroupEntity::getId));
        return wrapGroupPage(groupPage);
    }

    /**
     * 查询报名详情：报名字段 + 活动规则 + 商品图片 + SKU。
     */
    public GroupBuyApplyDetailVo queryApplyDetail(Long mchId, Long shopId, Long id) {
        permissionService.checkShop(mchId, shopId);
        GroupBuyApplyEntity apply = groupBuyApplyRepo.findOneById(id);
        checkApplyOwnership(apply, mchId, shopId);
        Page<GroupBuyApplyEntity> page = new Page<>(1, 1, 1);
        page.setRecords(Collections.singletonList(apply));
        GroupBuyApplyVo base = wrapApplyPage(page).getRecords().get(0);
        GroupBuyApplyDetailVo vo = BeanUtil.copyProperties(base, GroupBuyApplyDetailVo.class);
        GroupBuyActivityEntity activity = groupBuyActivityRepo.getOneById(apply.getActivityId(), "拼团活动不存在");
        vo.setActivityStatus(activity.getStatus());
        vo.setActivityMinPeople(activity.getMinPeople());
        vo.setActivityGroupLimit(activity.getGroupLimit());
        vo.setApplyBeginTime(activity.getApplyBeginTime());
        vo.setApplyEndTime(activity.getApplyEndTime());
        vo.setActivityBeginTime(activity.getActivityBeginTime());
        vo.setActivityEndTime(activity.getActivityEndTime());
        GroupBuySpuEntity spu = groupBuySpuRepo.getOneById(apply.getGroupBuySpuId(), "拼团商品不存在");
        vo.setSkus(listSkusBySpuId(spu.getId()));
        // 报名轮播图沿用拼团商品图：自定义图优先，否则回退源商品轮播图。
        List<String> images = new ArrayList<>(groupBuyImageService.resolveSpuImages(spu));
        if (images.isEmpty() && StrUtil.isNotBlank(vo.getMainImage())) {
            images.add(vo.getMainImage());
        }
        vo.setImages(images);
        return vo;
    }

    /**
     * 查询拼团商品详情：商品字段 + SKU。
     */
    public GroupBuyProductDetailVo queryProductDetail(Long mchId, Long shopId, Long id) {
        permissionService.checkShop(mchId, shopId);
        GroupBuySpuEntity spu = groupBuySpuRepo.findOneById(id);
        if (spu == null || !Objects.equals(spu.getMchId(), mchId) || !Objects.equals(spu.getShopId(), shopId)) {
            throw new BaseException("拼团商品不存在");
        }
        Page<GroupBuySpuEntity> page = new Page<>(1, 1, 1);
        page.setRecords(Collections.singletonList(spu));
        GroupBuySpuVo base = wrapSpuPage(page).getRecords().get(0);
        GroupBuyProductDetailVo vo = BeanUtil.copyProperties(base, GroupBuyProductDetailVo.class);
        vo.setSkus(listSkusBySpuId(spu.getId()));
        return vo;
    }

    /**
     * 查询团详情：概览字段 + 成员名单（团长在前，按下单时间排序）。
     */
    public GroupBuyGroupDetailVo queryGroupDetail(Long mchId, Long shopId, Long id) {
        permissionService.checkShop(mchId, shopId);
        GroupBuyGroupEntity group = groupBuyGroupRepo.findOneById(id);
        if (group == null || !Objects.equals(group.getMchId(), mchId) || !Objects.equals(group.getShopId(), shopId)) {
            throw new BaseException("拼团不存在");
        }
        Page<GroupBuyGroupEntity> page = new Page<>(1, 1, 1);
        page.setRecords(Collections.singletonList(group));
        GroupBuyGroupOverviewVo base = wrapGroupPage(page).getRecords().get(0);
        GroupBuyGroupDetailVo vo = BeanUtil.copyProperties(base, GroupBuyGroupDetailVo.class);
        List<GroupBuyOrderEntity> orders = groupBuyOrderRepo.lambdaQuery()
                .eq(GroupBuyOrderEntity::getGroupId, id)
                .eq(GroupBuyOrderEntity::getMchId, mchId)
                .eq(GroupBuyOrderEntity::getShopId, shopId)
                .list().stream()
                .sorted(Comparator
                        .comparing((GroupBuyOrderEntity item) -> Boolean.TRUE.equals(item.getIsLeader()) ? 0 : 1)
                        .thenComparing(GroupBuyOrderEntity::getCreateTime,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        Map<Long, MemberEntity> memberMap = toIdMap(memberRepo.findListByIds(ids(orders,
                GroupBuyOrderEntity::getMemberId)));
        Map<Long, OrderEntity> orderMap = toIdMap(orderRepo.findListByIds(ids(orders,
                GroupBuyOrderEntity::getOrderId)));
        vo.setMembers(orders.stream().map(item -> {
            GroupBuyGroupMemberVo member = new GroupBuyGroupMemberVo();
            member.setId(item.getId());
            member.setOrderId(item.getOrderId());
            member.setOrderNo(item.getOrderNo());
            member.setIsLeader(item.getIsLeader());
            member.setOrderStatus(item.getStatus());
            member.setCreateTime(item.getCreateTime());
            MemberEntity memberEntity = memberMap.get(item.getMemberId());
            if (memberEntity != null) {
                member.setMemberName(memberEntity.getNickname());
                member.setMemberAvatar(memberEntity.getAvatar());
            }
            OrderEntity order = orderMap.get(item.getOrderId());
            if (order != null) {
                member.setActualAmount(order.getFinalAmount());
                member.setPayTime(order.getPaySuccessTime());
            }
            return member;
        }).collect(Collectors.toList()));
        return vo;
    }

    /**
     * 校验报名记录归属当前商户和店铺，越权时按不存在处理。
     */
    private void checkApplyOwnership(GroupBuyApplyEntity apply, Long mchId, Long shopId) {
        if (apply == null || !Objects.equals(apply.getMchId(), mchId) || !Objects.equals(apply.getShopId(), shopId)) {
            throw new BaseException("报名记录不存在");
        }
    }

    private List<GroupBuySkuEntity> listSkusBySpuId(Long groupBuySpuId) {
        return groupBuySkuRepo.lambdaQuery()
                .eq(GroupBuySkuEntity::getGroupBuySpuId, groupBuySpuId)
                .orderByAsc(GroupBuySkuEntity::getId)
                .list();
    }

    /**
     * 批量包装商家报名记录。
     */
    private IPage<GroupBuyApplyVo> wrapApplyPage(IPage<GroupBuyApplyEntity> page) {
        List<GroupBuyApplyEntity> applies = page.getRecords();
        if (applies.isEmpty()) {
            return page.convert(item -> new GroupBuyApplyVo());
        }
        // 本页关联对象统一批量加载，避免报名列表逐行查询活动、商品和店铺。
        Map<Long, GroupBuyActivityEntity> activityMap = toIdMap(groupBuyActivityRepo.findListByIds(ids(applies,
                GroupBuyApplyEntity::getActivityId)));
        Map<Long, GroupBuySpuEntity> spuMap = toIdMap(groupBuySpuRepo.findListByIds(ids(applies,
                GroupBuyApplyEntity::getGroupBuySpuId)));
        Map<Long, ShopEntity> shopMap = toIdMap(shopRepo.findListByIds(ids(applies,
                GroupBuyApplyEntity::getShopId)));
        Map<Long, Integer> stockMap = groupStockMap(spuMap.keySet());
        Map<Long, Long> skuCountMap = spuMap.isEmpty() ? Collections.emptyMap()
                : groupBuySkuRepo.lambdaQuery()
                        .in(GroupBuySkuEntity::getGroupBuySpuId, spuMap.keySet())
                        .list().stream()
                        .collect(Collectors.groupingBy(GroupBuySkuEntity::getGroupBuySpuId,
                                Collectors.counting()));
        Map<Long, String> sourceImageMap = groupBuyImageService.findSourceSpuMainImageMap(
                spuMap.values().stream().map(GroupBuySpuEntity::getSpuId).collect(Collectors.toSet()));
        return page.convert(apply -> toApplyVo(apply, activityMap, spuMap, shopMap, stockMap, skuCountMap,
                sourceImageMap));
    }

    /**
     * 批量包装商家拼团商品。
     */
    private IPage<GroupBuySpuVo> wrapSpuPage(IPage<GroupBuySpuEntity> page) {
        List<GroupBuySpuEntity> spus = page.getRecords();
        if (spus.isEmpty()) {
            return page.convert(item -> new GroupBuySpuVo());
        }
        // 商品页同时补活动、店铺、库存、销量和报名信息，均从本页ID集合批量预取。
        Map<Long, GroupBuyActivityEntity> activityMap = toIdMap(groupBuyActivityRepo.findListByIds(ids(spus,
                GroupBuySpuEntity::getActivityId)));
        Map<Long, ShopEntity> shopMap = toIdMap(shopRepo.findListByIds(ids(spus,
                GroupBuySpuEntity::getShopId)));
        Set<Long> spuIds = ids(spus, GroupBuySpuEntity::getId);
        List<GroupBuySkuEntity> skus = groupBuySkuRepo.lambdaQuery()
                .in(GroupBuySkuEntity::getGroupBuySpuId, spuIds)
                .list();
        Map<Long, Integer> stockMap = skus.stream()
                .collect(Collectors.groupingBy(GroupBuySkuEntity::getGroupBuySpuId,
                        Collectors.summingInt(sku -> sku.getStock() == null ? 0 : sku.getStock())));
        Map<Long, Long> skuCountMap = skus.stream()
                .collect(Collectors.groupingBy(GroupBuySkuEntity::getGroupBuySpuId, Collectors.counting()));
        Map<Long, String> sourceImageMap = groupBuyImageService.findSourceSpuMainImageMap(ids(spus,
                GroupBuySpuEntity::getSpuId));
        List<GroupBuyOrderEntity> paidOrders = listPaidOrders(spuIds);
        Map<Long, BigDecimal> soldAmountMap = soldAmountMap(paidOrders);
        Map<Long, Long> salesMap = paidOrders.stream()
                .collect(Collectors.groupingBy(GroupBuyOrderEntity::getGroupBuySpuId, Collectors.counting()));
        // 报名备注与时间来自报名记录，同一商品多次报名时取最新一条。
        Map<Long, GroupBuyApplyEntity> applyMap = groupBuyApplyRepo.lambdaQuery()
                .in(GroupBuyApplyEntity::getGroupBuySpuId, spuIds)
                .orderByDesc(GroupBuyApplyEntity::getCreateTime)
                .list().stream()
                .collect(Collectors.toMap(GroupBuyApplyEntity::getGroupBuySpuId, Function.identity(), (a, b) -> a));
        return page.convert(spu -> toSpuVo(spu, activityMap, shopMap, stockMap, sourceImageMap,
                soldAmountMap, skuCountMap, salesMap, applyMap));
    }

    /**
     * 批量包装商家拼团订单。
     */
    private IPage<GroupBuyOrderVo> wrapOrderPage(IPage<GroupBuyOrderEntity> page) {
        List<GroupBuyOrderEntity> groupBuyOrders = page.getRecords();
        if (groupBuyOrders.isEmpty()) {
            return page.convert(item -> new GroupBuyOrderVo());
        }
        // 订单页所需团、SKU、SPU、活动、主订单和会员信息按本页订单统一预取。
        Map<Long, GroupBuyGroupEntity> groupMap = toIdMap(groupBuyGroupRepo.findListByIds(ids(groupBuyOrders,
                GroupBuyOrderEntity::getGroupId)));
        Map<Long, GroupBuySkuEntity> skuMap = toIdMap(groupBuySkuRepo.findListByIds(ids(groupBuyOrders,
                GroupBuyOrderEntity::getGroupBuySkuId)));
        Map<Long, GroupBuySpuEntity> spuMap = toIdMap(groupBuySpuRepo.findListByIds(ids(groupBuyOrders,
                GroupBuyOrderEntity::getGroupBuySpuId)));
        Map<Long, GroupBuyActivityEntity> activityMap = toIdMap(groupBuyActivityRepo.findListByIds(ids(groupBuyOrders,
                GroupBuyOrderEntity::getActivityId)));
        Map<Long, OrderEntity> orderMap = toIdMap(orderRepo.findListByIds(ids(groupBuyOrders,
                GroupBuyOrderEntity::getOrderId)));
        Map<Long, MemberEntity> memberMap = toIdMap(memberRepo.findListByIds(ids(groupBuyOrders,
                GroupBuyOrderEntity::getMemberId)));
        Map<Long, String> sourceImageMap = groupBuyImageService.findSourceSpuMainImageMap(
                spuMap.values().stream().map(GroupBuySpuEntity::getSpuId).collect(Collectors.toSet()));
        return page.convert(groupBuyOrder -> toOrderVo(groupBuyOrder, groupMap, skuMap, spuMap, activityMap, orderMap,
                memberMap, sourceImageMap));
    }

    /**
     * 批量包装当前店铺的团概览。
     */
    private IPage<GroupBuyGroupOverviewVo> wrapGroupPage(IPage<GroupBuyGroupEntity> page) {
        List<GroupBuyGroupEntity> groups = page.getRecords();
        if (groups.isEmpty()) {
            return page.convert(item -> new GroupBuyGroupOverviewVo());
        }
        // 团概览只补商品与团长资料，避免逐团访问关联表。
        Map<Long, GroupBuySpuEntity> spuMap = toIdMap(groupBuySpuRepo.findListByIds(ids(groups,
                GroupBuyGroupEntity::getGroupBuySpuId)));
        Map<Long, MemberEntity> memberMap = toIdMap(memberRepo.findListByIds(ids(groups,
                GroupBuyGroupEntity::getLeaderMemberId)));
        Map<Long, String> sourceImageMap = groupBuyImageService.findSourceSpuMainImageMap(
                spuMap.values().stream().map(GroupBuySpuEntity::getSpuId).collect(Collectors.toSet()));
        return page.convert(group -> {
            GroupBuyGroupOverviewVo vo = BeanUtil.copyProperties(group, GroupBuyGroupOverviewVo.class);
            GroupBuySpuEntity spu = spuMap.get(group.getGroupBuySpuId());
            if (spu != null) {
                vo.setProductName(spu.getName());
                vo.setProductImage(spu.getMainImage() == null || spu.getMainImage().trim().isEmpty()
                        ? sourceImageMap.get(spu.getSpuId()) : spu.getMainImage());
            }
            MemberEntity leader = memberMap.get(group.getLeaderMemberId());
            if (leader != null) {
                vo.setLeaderMemberName(leader.getNickname());
                vo.setLeaderMemberAvatar(leader.getAvatar());
            }
            return vo;
        });
    }

    /**
     * 将当前店铺报名实体组合为列表视图。
     */
    private GroupBuyApplyVo toApplyVo(GroupBuyApplyEntity apply,
                                      Map<Long, GroupBuyActivityEntity> activityMap,
                                      Map<Long, GroupBuySpuEntity> spuMap,
                                      Map<Long, ShopEntity> shopMap,
                                      Map<Long, Integer> stockMap,
                                      Map<Long, Long> skuCountMap,
                                      Map<Long, String> sourceImageMap) {
        GroupBuyApplyVo vo = BeanUtil.copyProperties(apply, GroupBuyApplyVo.class);
        GroupBuyActivityEntity activity = activityMap.get(apply.getActivityId());
        GroupBuySpuEntity spu = spuMap.get(apply.getGroupBuySpuId());
        ShopEntity shop = shopMap.get(apply.getShopId());
        if (activity != null) {
            vo.setActivityName(activity.getName());
        }
        if (spu != null) {
            vo.setSpuName(spu.getName());
            // 自定义拼团图为空时使用原SPU主图，保持商品图片实时更新。
            vo.setMainImage(spu.getMainImage() == null || spu.getMainImage().trim().isEmpty()
                    ? sourceImageMap.get(spu.getSpuId()) : spu.getMainImage());
            vo.setDetailDesc(spu.getDetailDesc());
            vo.setMinGroupPrice(spu.getMinGroupPrice());
            vo.setMaxGroupPrice(spu.getMaxGroupPrice());
            vo.setMinOriginPrice(spu.getMinOriginPrice());
            vo.setMaxOriginPrice(spu.getMaxOriginPrice());
            vo.setGroupStock(stockMap.getOrDefault(spu.getId(), 0));
            vo.setSkuCount(skuCountMap.getOrDefault(spu.getId(), 0L));
        }
        if (shop != null) {
            vo.setShopName(shop.getShopName());
        }
        return vo;
    }

    /**
     * 将当前店铺拼团商品实体组合为列表视图。
     */
    private GroupBuySpuVo toSpuVo(GroupBuySpuEntity spu,
                                  Map<Long, GroupBuyActivityEntity> activityMap,
                                  Map<Long, ShopEntity> shopMap,
                                  Map<Long, Integer> stockMap,
                                  Map<Long, String> sourceImageMap,
                                  Map<Long, BigDecimal> soldAmountMap,
                                  Map<Long, Long> skuCountMap,
                                  Map<Long, Long> salesMap,
                                  Map<Long, GroupBuyApplyEntity> applyMap) {
        GroupBuySpuVo vo = BeanUtil.copyProperties(spu, GroupBuySpuVo.class);
        // 返回覆盖图、源图和最终图，后台可清晰区分图片来源。
        groupBuyImageService.fillSpuMainImages(vo, spu, sourceImageMap.get(spu.getSpuId()));
        vo.setGroupStock(stockMap.getOrDefault(spu.getId(), 0));
        // 销量与成交金额按已支付链路订单实时统计，不依赖冗余字段。
        vo.setSoldAmount(soldAmountMap.getOrDefault(spu.getId(), BigDecimal.ZERO));
        vo.setSales(salesMap.getOrDefault(spu.getId(), 0L));
        vo.setSkuCount(skuCountMap.getOrDefault(spu.getId(), 0L));
        GroupBuyApplyEntity apply = applyMap.get(spu.getId());
        if (apply != null) {
            vo.setApplyTime(apply.getCreateTime());
            vo.setAuditTime(apply.getUpdateTime());
            vo.setApplyRemark(apply.getApplyRemark());
            vo.setAuditRemark(apply.getAuditRemark());
        }
        GroupBuyActivityEntity activity = activityMap.get(spu.getActivityId());
        ShopEntity shop = shopMap.get(spu.getShopId());
        if (activity != null) {
            vo.setActivityName(activity.getName());
            vo.setMinPeople(activity.getMinPeople());
            vo.setActivityStatus(activity.getStatus());
            vo.setActivityBeginTime(activity.getActivityBeginTime());
            vo.setActivityEndTime(activity.getActivityEndTime());
            LocalDateTime now = LocalDateTime.now();
            vo.setActivityPurchasable(Boolean.TRUE.equals(activity.getIsEnabled())
                    && GroupBuyActivityStatusEnum.ACTIVITY_STARTED.equalsValue(activity.getStatus())
                    && activity.getActivityBeginTime() != null && !now.isBefore(activity.getActivityBeginTime())
                    && activity.getActivityEndTime() != null && now.isBefore(activity.getActivityEndTime()));
        }
        if (shop != null) {
            vo.setShopName(shop.getShopName());
        }
        return vo;
    }

    /**
     * 将当前店铺参与记录与关联数据组合为订单列表视图。
     */
    private GroupBuyOrderVo toOrderVo(GroupBuyOrderEntity groupBuyOrder,
                                      Map<Long, GroupBuyGroupEntity> groupMap,
                                      Map<Long, GroupBuySkuEntity> skuMap,
                                      Map<Long, GroupBuySpuEntity> spuMap,
                                      Map<Long, GroupBuyActivityEntity> activityMap,
                                      Map<Long, OrderEntity> orderMap,
                                      Map<Long, MemberEntity> memberMap,
                                      Map<Long, String> sourceImageMap) {
        GroupBuyOrderVo vo = BeanUtil.copyProperties(groupBuyOrder, GroupBuyOrderVo.class);
        // 拼团参与状态独立于主订单状态，列表按参与状态展示退款和关闭过程。
        vo.setOrderStatus(groupBuyOrder.getStatus());
        GroupBuyGroupEntity group = groupMap.get(groupBuyOrder.getGroupId());
        GroupBuySkuEntity sku = skuMap.get(groupBuyOrder.getGroupBuySkuId());
        GroupBuySpuEntity spu = spuMap.get(groupBuyOrder.getGroupBuySpuId());
        GroupBuyActivityEntity activity = activityMap.get(groupBuyOrder.getActivityId());
        OrderEntity order = orderMap.get(groupBuyOrder.getOrderId());
        MemberEntity member = memberMap.get(groupBuyOrder.getMemberId());
        if (group != null) {
            vo.setGroupNo(group.getGroupNo());
            vo.setGroupStatus(group.getStatus());
            vo.setGroupMinPeople(group.getMinPeople());
            vo.setGroupMemberCount(group.getMemberCount());
            vo.setGroupReservedMemberCount(group.getReservedMemberCount());
        }
        if (sku != null) {
            vo.setGroupPrice(sku.getGroupPrice());
        }
        if (spu != null) {
            vo.setProductName(spu.getName());
            vo.setProductImage(spu.getMainImage() == null || spu.getMainImage().trim().isEmpty()
                    ? sourceImageMap.get(spu.getSpuId()) : spu.getMainImage());
        }
        if (activity != null) {
            vo.setActivityName(activity.getName());
        }
        if (order != null) {
            vo.setActualAmount(order.getFinalAmount());
            vo.setPayTime(order.getPaySuccessTime());
        }
        if (member != null) {
            vo.setMemberName(member.getNickname());
            vo.setMemberAvatar(member.getAvatar());
        }
        return vo;
    }

    /**
     * 查询拼团商品下已支付链路订单，供销量与成交金额共用。
     */
    private List<GroupBuyOrderEntity> listPaidOrders(Collection<Long> groupBuySpuIds) {
        if (groupBuySpuIds.isEmpty()) {
            return Collections.emptyList();
        }
        return groupBuyOrderRepo.lambdaQuery()
                .in(GroupBuyOrderEntity::getGroupBuySpuId, groupBuySpuIds)
                .in(GroupBuyOrderEntity::getStatus, PAID_ORDER_STATUSES)
                .list();
    }

    /**
     * 按拼团SPU汇总已支付链路订单的实付金额。
     */
    private Map<Long, BigDecimal> soldAmountMap(List<GroupBuyOrderEntity> paidOrders) {
        if (paidOrders.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, OrderEntity> orderMap = toIdMap(orderRepo.findListByIds(ids(paidOrders,
                GroupBuyOrderEntity::getOrderId)));
        Map<Long, BigDecimal> result = new java.util.HashMap<>();
        for (GroupBuyOrderEntity item : paidOrders) {
            OrderEntity order = orderMap.get(item.getOrderId());
            if (order == null || order.getFinalAmount() == null) {
                continue;
            }
            result.merge(item.getGroupBuySpuId(), order.getFinalAmount(), BigDecimal::add);
        }
        return result;
    }

    /**
     * 汇总当前页拼团商品的SKU库存。
     */
    private Map<Long, Integer> groupStockMap(Collection<Long> groupBuySpuIds) {
        if (groupBuySpuIds.isEmpty()) {
            return java.util.Collections.emptyMap();
        }
        // 同一拼团SPU可能配置多个SKU，库存展示需按SPU汇总。
        return groupBuySkuRepo.lambdaQuery()
                .in(GroupBuySkuEntity::getGroupBuySpuId, groupBuySpuIds)
                .list().stream()
                .collect(Collectors.groupingBy(GroupBuySkuEntity::getGroupBuySpuId,
                        Collectors.summingInt(sku -> sku.getStock() == null ? 0 : sku.getStock())));
    }

    /**
     * 提取批量查询所需的非空关联ID。
     */
    private <T> Set<Long> ids(Collection<T> records, Function<T, Long> mapper) {
        // 过滤空关联ID后再批量查询，避免生成无意义的 IN 条件。
        return records.stream().map(mapper).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
    }

    /**
     * 将批量查询结果转为主键映射。
     */
    private <T extends com.yeshimin.yeahboot.common.domain.base.BaseEntity<T>> Map<Long, T> toIdMap(
            Collection<T> entities) {
        // 将批量结果转为主键索引，供分页记录转换复用。
        return entities.stream().collect(Collectors.toMap(T::getId, Function.identity()));
    }
}