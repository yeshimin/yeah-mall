package com.yeshimin.yeahboot.admin.notification;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.enums.AuthSubjectEnum;
import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.data.repository.CompensationLogRepo;
import com.yeshimin.yeahboot.data.repository.SysUserRepo;
import com.yeshimin.yeahboot.notification.common.enums.NotifMessageTargetTypeEnum;
import com.yeshimin.yeahboot.notification.common.enums.NotifMessageTypeEnum;
import com.yeshimin.yeahboot.notification.domain.dto.NotifMessageSendDto;
import com.yeshimin.yeahboot.notification.service.NotifMessageService;
import com.yeshimin.yeahboot.service.event.CompensationFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 补偿任务失败告警监听器。
 *
 * <p>补偿日志保存成功后，向所有启用的平台管理员发送站内信；站内信事件会复用现有
 * WebSocket 推送能力，在线管理员可实时收到提醒。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminCompensationAlertListener {

    /**
     * 同一业务告警抑制时间
     */
    private static final Duration ITEM_DEDUPE_TTL = Duration.ofMinutes(10);

    /**
     * 同一任务在抑制时间内的最大告警条数
     */
    private static final int MAX_ALERTS_PER_JOB = 5;

    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final CacheService cacheService;
    private final SysUserRepo sysUserRepo;
    private final NotifMessageService notifMessageService;
    private final CompensationLogRepo compensationLogRepo;

    /**
     * 数据库事务提交后发送补偿告警。
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handle(CompensationFailedEvent event) {
        if (event.getLogId() == null) {
            return;
        }
        try {
            if (this.isDuplicate(event)) {
                this.compensationLogRepo.markAlertSkipped(event.getLogId());
                log.info("补偿告警已抑制（同一业务重复），logId={}, jobCode={}, bizType={}, bizId={}",
                        event.getLogId(), event.getJobCode(), event.getBizType(), event.getBizId());
                return;
            }
            if (this.exceedsJobLimit(event)) {
                this.compensationLogRepo.markAlertSkipped(event.getLogId());
                log.warn("补偿告警已抑制（任务告警过多），logId={}, jobCode={}",
                        event.getLogId(), event.getJobCode());
                return;
            }

            List<Long> adminIds = this.sysUserRepo.findAllEnabledIds();
            if (adminIds.isEmpty()) {
                this.compensationLogRepo.markAlertSkipped(event.getLogId());
                log.warn("补偿告警未发送：没有启用的管理端用户，logId={}", event.getLogId());
                return;
            }

            NotifMessageSendDto dto = new NotifMessageSendDto();
            dto.setReceiverSubject(AuthSubjectEnum.ADMIN.getValue());
            dto.setMessageType(NotifMessageTypeEnum.SYSTEM.getValue());
            dto.setTargetType(NotifMessageTargetTypeEnum.USER.getValue());
            dto.setReceiverUserIds(adminIds);
            dto.setTitle(this.truncate("[补偿告警] " + event.getJobName(), 128));
            dto.setContent(this.buildContent(event));
            dto.setBizType("COMPENSATION");
            dto.setBizId(String.valueOf(event.getLogId()));
            dto.setLinkUrl("/mall/compensation?logId=" + event.getLogId());
            this.notifMessageService.send(dto, "system", 0L, "系统监控", adminIds);
            this.compensationLogRepo.markAlertSent(event.getLogId());
            log.info("补偿告警已发送，logId={}, jobCode={}, receivers={}",
                    event.getLogId(), event.getJobCode(), adminIds.size());
        } catch (Exception e) {
            log.error("补偿告警发送失败，logId={}, jobCode={}",
                    event.getLogId(), event.getJobCode(), e);
        }
    }

    /**
     * 同一任务、同一业务在抑制窗口内只告警一次。
     */
    private boolean isDuplicate(CompensationFailedEvent event) {
        String key = String.format("yeah:compensation:alert:item:%s:%s:%s",
                event.getJobCode(),
                StrUtil.blankToDefault(event.getBizType(), "-"),
                StrUtil.blankToDefault(event.getBizId(), "-"));
        Boolean first = this.cacheService.setIfAbsent(key, "1", ITEM_DEDUPE_TTL);
        return Boolean.FALSE.equals(first);
    }

    /**
     * 同一任务在抑制窗口内的告警条数上限，避免批量失败刷屏。
     */
    private boolean exceedsJobLimit(CompensationFailedEvent event) {
        String key = "yeah:compensation:alert:rate:" + event.getJobCode();
        Long count = this.cacheService.increase(key);
        if (count != null && count == 1L) {
            this.cacheService.expire(key, ITEM_DEDUPE_TTL);
        }
        return count != null && count > MAX_ALERTS_PER_JOB;
    }

    private String buildContent(CompensationFailedEvent event) {
        return String.format(
                "任务：%s（%s）%n业务：%s / %s%n说明：%s%n异常：%s%n时间：%s%n请到「商城管理 - 补偿监控」查看详情。",
                event.getJobName(),
                event.getJobCode(),
                StrUtil.blankToDefault(event.getBizType(), "-"),
                StrUtil.blankToDefault(event.getBizId(), "-"),
                StrUtil.blankToDefault(event.getMessage(), "-"),
                StrUtil.blankToDefault(event.getErrorType(), "-"),
                LocalDateTime.now().format(TIME_FORMATTER));
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
