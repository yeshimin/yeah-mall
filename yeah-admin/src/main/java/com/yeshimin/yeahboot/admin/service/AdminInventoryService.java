package com.yeshimin.yeahboot.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.enums.AuthSubjectEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.common.utils.WebContextUtils;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryNotifyDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryShopQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryShopSummaryVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.notification.common.enums.NotifMessageTargetTypeEnum;
import com.yeshimin.yeahboot.notification.common.enums.NotifMessageTypeEnum;
import com.yeshimin.yeahboot.notification.domain.dto.NotifMessageSendDto;
import com.yeshimin.yeahboot.notification.service.NotifMessageService;
import com.yeshimin.yeahboot.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;

/**
 * 平台库存监管只读查询与店铺核查通知，不提供任何库存余额变更入口。
 */
@Service
@RequiredArgsConstructor
public class AdminInventoryService {

    private final InventoryService inventoryService;
    private final ShopRepo shopRepo;
    private final NotifMessageService notifMessageService;

    public IPage<InventoryShopSummaryVo> queryShops(InventoryShopQueryDto query) {
        if (query.getState() != null && !query.getState().trim().isEmpty()
                && !Arrays.asList("normal", "warning", "danger").contains(query.getState())) {
            throw new BaseException("店铺库存状态不正确");
        }
        return inventoryService.queryShops(new Page<>(query.getPage(), query.getLimit()), query);
    }

    public IPage<InventoryLedgerVo> queryAbnormal(InventoryLedgerQueryDto query) {
        query.setAbnormal(true);
        return inventoryService.queryLedger(new Page<>(query.getPage(), query.getLimit()), query);
    }

    public IPage<InventorySkuVo> queryShopSkus(Long shopId, InventorySkuQueryDto query) {
        if (shopId == null) {
            throw new IllegalArgumentException("店铺ID不能为空");
        }
        if (shopRepo.findOneById(shopId) == null) {
            throw new BaseException("店铺不存在");
        }
        query.setShopId(shopId);
        if (query.getState() != null && !query.getState().trim().isEmpty()
                && !Arrays.asList("normal", "warning", "out").contains(query.getState())) {
            throw new BaseException("库存状态不正确");
        }
        return inventoryService.querySkus(new Page<>(query.getPage(), query.getLimit()), query);
    }

    @Transactional(rollbackFor = Exception.class)
    public void notifyShop(InventoryNotifyDto dto) {
        ShopEntity shop = shopRepo.findOneById(dto.getShopId());
        if (shop == null) {
            throw new BaseException("店铺不存在");
        }
        if (shop.getMchId() == null || shop.getMchId() < 1) {
            throw new BaseException("店铺未绑定商家用户，无法发送站内信");
        }
        NotifMessageSendDto message = new NotifMessageSendDto();
        message.setReceiverSubject(AuthSubjectEnum.MERCHANT.getValue());
        message.setMessageType(NotifMessageTypeEnum.BUSINESS.getValue());
        message.setTargetType(NotifMessageTargetTypeEnum.USER.getValue());
        message.setReceiverUserIds(Collections.singletonList(shop.getMchId()));
        message.setTitle("请核查店铺库存");
        String content = "平台发现店铺「" + shop.getShopName() + "」库存存在异常，请及时核查库存流水与实物库存。";
        if (dto.getRemark() != null && !dto.getRemark().trim().isEmpty()) {
            content += "核查说明：" + dto.getRemark().trim();
        }
        message.setContent(content);
        message.setBizType("INVENTORY_CHECK");
        message.setBizId(String.valueOf(shop.getId()));
        notifMessageService.send(message, AuthSubjectEnum.ADMIN.getValue(), WebContextUtils.getUserId(),
                WebContextUtils.getUsername(), Collections.singletonList(shop.getMchId()));
    }
}
