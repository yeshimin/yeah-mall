package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.IdUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberGrowthLedgerEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberLevelEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.MemberGrowthLedgerRepo;
import com.yeshimin.yeahboot.data.repository.MemberLevelRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(rollbackFor = Exception.class)
public class MemberGrowthService {

    private final MemberRepo memberRepo;
    private final MemberLevelRepo memberLevelRepo;
    private final MemberGrowthLedgerRepo memberGrowthLedgerRepo;

    public void grantForOrderComplete(OrderEntity order) {
        long growth = order.getFinalAmount() == null ? 0L : order.getFinalAmount().longValue();
        if (growth <= 0) {
            return;
        }
        this.apply(order.getMemberId(), growth, "ORDER_COMPLETE", order.getId(), order.getOrderNo(),
                "订单完成奖励成长值");
    }

    public void manualAdjust(Long memberId, Long changeGrowth, String remark) {
        if (changeGrowth == null || changeGrowth == 0) {
            throw new BaseException("调整成长值不能为0");
        }
        long adjustId = IdUtil.getSnowflakeNextId();
        String description = remark == null || remark.trim().isEmpty()
                ? "平台调整成长值" : "平台调整成长值：" + remark.trim();
        this.apply(memberId, changeGrowth, "MANUAL_ADJUST", adjustId, "ADJ" + adjustId, description);
    }

    private void apply(Long memberId, long changeGrowth, String bizType, Long bizId, String bizNo,
                       String description) {
        MemberEntity member = memberRepo.findOneByIdForUpdate(memberId);
        if (member == null) {
            throw new BaseException("会员不存在");
        }
        if (memberGrowthLedgerRepo.existsByBiz(bizType, bizId)) {
            return;
        }
        long before = member.getGrowthValue() == null ? 0L : member.getGrowthValue();
        long after = Math.addExact(before, changeGrowth);
        if (after < 0) {
            throw new BaseException("成长值不足，不能扣减");
        }
        member.setGrowthValue(after);
        member.setLevelId(this.resolveLevelId(after));
        memberRepo.updateById(member);

        MemberGrowthLedgerEntity ledger = new MemberGrowthLedgerEntity();
        ledger.setMemberId(memberId);
        ledger.setChangeGrowth(changeGrowth);
        ledger.setBalanceBefore(before);
        ledger.setBalanceAfter(after);
        ledger.setBizType(bizType);
        ledger.setBizId(bizId);
        ledger.setBizNo(bizNo == null ? "" : bizNo);
        ledger.setDescription(description);
        memberGrowthLedgerRepo.save(ledger);
    }

    private Long resolveLevelId(long growthValue) {
        List<MemberLevelEntity> levels = memberLevelRepo.findEnabledOrderByMinGrowthDesc();
        for (MemberLevelEntity level : levels) {
            if (level.getMinGrowth() != null && growthValue >= level.getMinGrowth()) {
                return level.getId();
            }
        }
        return null;
    }
}
