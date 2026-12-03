-- 可选定时任务开关增量。
-- 新库默认关闭可选任务；订单超时取消、自动收货、退款补偿不受影响。

START TRANSACTION;

SET @job_flag_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 3700 AS UNSIGNED
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @job_flag_seed_id + 10, 'job', 'job.seckill.quota-check.enabled',
       '秒杀超时检查任务', 'false', 4, '1', 0, 10,
       '可选定时任务，默认关闭；订单超时取消、自动收货、退款补偿不受影响'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'job.seckill.quota-check.enabled'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @job_flag_seed_id + 11, 'job', 'job.group-buy.settlement.enabled',
       '拼团结算任务', 'false', 4, '1', 0, 20,
       '可选定时任务，默认关闭；开启前需确认拼团业务已启用'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'job.group-buy.settlement.enabled'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @job_flag_seed_id + 12, 'job', 'job.points-order.auto-complete.enabled',
       '积分订单自动完成任务', 'false', 4, '1', 0, 30,
       '可选定时任务，默认关闭；开启前需确认积分商城业务已启用'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'job.points-order.auto-complete.enabled'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @job_flag_seed_id + 13, 'job', 'job.delivery.tracking-sync.enabled',
       '物流轨迹同步任务', 'false', 4, '1', 0, 40,
       '可选定时任务，默认关闭；未配置聚合快递时也会自动跳过'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'job.delivery.tracking-sync.enabled'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @job_flag_seed_id + 14, 'job', 'job.storage.clean.enabled',
       '过期存储清理任务', 'false', 4, '1', 0, 50,
       '可选定时任务，默认关闭；关闭后未使用文件不会自动清理'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'job.storage.clean.enabled'
);

COMMIT;

-- 本地演示开启示例（按需手动执行）：
-- UPDATE sys_config SET config_value = 'true'
-- WHERE deleted = 0 AND config_key IN (
--     'job.seckill.quota-check.enabled',
--     'job.group-buy.settlement.enabled',
--     'job.points-order.auto-complete.enabled'
-- );