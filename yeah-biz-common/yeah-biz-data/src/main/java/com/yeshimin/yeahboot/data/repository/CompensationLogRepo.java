package com.yeshimin.yeahboot.data.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.common.enums.CompensationAlertStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationLogStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationLogTypeEnum;
import com.yeshimin.yeahboot.data.domain.dto.CompensationLogQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.CompensationLogEntity;
import com.yeshimin.yeahboot.data.domain.vo.CompensationStatsVo;
import com.yeshimin.yeahboot.data.mapper.CompensationLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
@Repository
public class CompensationLogRepo extends BaseRepo<CompensationLogMapper, CompensationLogEntity> {

    /**
     * 分页查询补偿日志。
     */
    public IPage<CompensationLogEntity> query(Page<CompensationLogEntity> page, CompensationLogQueryDto dto) {
        LambdaQueryWrapper<CompensationLogEntity> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(StrUtil.isNotBlank(dto.getJobCode()), CompensationLogEntity::getJobCode, dto.getJobCode())
                .eq(StrUtil.isNotBlank(dto.getLogType()), CompensationLogEntity::getLogType, dto.getLogType())
                .eq(StrUtil.isNotBlank(dto.getStatus()), CompensationLogEntity::getStatus, dto.getStatus())
                .eq(StrUtil.isNotBlank(dto.getBizType()), CompensationLogEntity::getBizType, dto.getBizType())
                .like(StrUtil.isNotBlank(dto.getBizId()), CompensationLogEntity::getBizId, dto.getBizId())
                .ge(dto.getBeginTime() != null, CompensationLogEntity::getCreateTime, dto.getBeginTime())
                .le(dto.getEndTime() != null, CompensationLogEntity::getCreateTime, dto.getEndTime())
                .and(StrUtil.isNotBlank(dto.getKeyword()), w -> w
                        .like(CompensationLogEntity::getMessage, dto.getKeyword())
                        .or()
                        .like(CompensationLogEntity::getBizId, dto.getKeyword())
                        .or()
                        .like(CompensationLogEntity::getJobName, dto.getKeyword()))
                .orderByDesc(CompensationLogEntity::getId);
        return this.page(page, wrapper);
    }

    /**
     * 查询补偿监控统计。
     */
    public CompensationStatsVo stats() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime last24h = now.minusHours(24);

        CompensationStatsVo stats = new CompensationStatsVo();
        stats.setTodayTotal(this.lambdaQuery()
                .eq(CompensationLogEntity::getLogType, CompensationLogTypeEnum.ITEM.getValue())
                .ge(CompensationLogEntity::getCreateTime, todayStart)
                .count());
        stats.setTodaySuccess(this.lambdaQuery()
                .eq(CompensationLogEntity::getLogType, CompensationLogTypeEnum.ITEM.getValue())
                .eq(CompensationLogEntity::getStatus, CompensationLogStatusEnum.SUCCESS.getValue())
                .ge(CompensationLogEntity::getCreateTime, todayStart)
                .count());
        stats.setTodayFailed(this.lambdaQuery()
                .eq(CompensationLogEntity::getLogType, CompensationLogTypeEnum.ITEM.getValue())
                .eq(CompensationLogEntity::getStatus, CompensationLogStatusEnum.FAILED.getValue())
                .ge(CompensationLogEntity::getCreateTime, todayStart)
                .count());
        stats.setTodayAlertSent(this.lambdaQuery()
                .eq(CompensationLogEntity::getAlertStatus, CompensationAlertStatusEnum.SENT.getValue())
                .ge(CompensationLogEntity::getCreateTime, todayStart)
                .count());
        stats.setPendingAlerts(this.lambdaQuery()
                .eq(CompensationLogEntity::getLogType, CompensationLogTypeEnum.ITEM.getValue())
                .eq(CompensationLogEntity::getStatus, CompensationLogStatusEnum.FAILED.getValue())
                .eq(CompensationLogEntity::getAlertStatus, CompensationAlertStatusEnum.NONE.getValue())
                .ge(CompensationLogEntity::getCreateTime, last24h)
                .count());
        stats.setLast24hFailed(this.lambdaQuery()
                .eq(CompensationLogEntity::getLogType, CompensationLogTypeEnum.ITEM.getValue())
                .eq(CompensationLogEntity::getStatus, CompensationLogStatusEnum.FAILED.getValue())
                .ge(CompensationLogEntity::getCreateTime, last24h)
                .count());
        return stats;
    }

    /**
     * 标记告警已发送。
     */
    public boolean markAlertSent(Long id) {
        return this.lambdaUpdate()
                .eq(CompensationLogEntity::getId, id)
                .eq(CompensationLogEntity::getAlertStatus, CompensationAlertStatusEnum.NONE.getValue())
                .set(CompensationLogEntity::getAlertStatus, CompensationAlertStatusEnum.SENT.getValue())
                .set(CompensationLogEntity::getAlertTime, LocalDateTime.now())
                .update();
    }

    /**
     * 标记告警已抑制。
     */
    public boolean markAlertSkipped(Long id) {
        return this.lambdaUpdate()
                .eq(CompensationLogEntity::getId, id)
                .eq(CompensationLogEntity::getAlertStatus, CompensationAlertStatusEnum.NONE.getValue())
                .set(CompensationLogEntity::getAlertStatus, CompensationAlertStatusEnum.SKIPPED.getValue())
                .set(CompensationLogEntity::getAlertTime, LocalDateTime.now())
                .update();
    }
}
