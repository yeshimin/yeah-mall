-- 补偿监控增量：补偿日志表、平台菜单与查询权限。
-- 请人工确认后执行；执行后需退出重新登录刷新动态菜单。
-- 菜单和查询权限默认授予角色ID=1，其他角色请在平台后台“资源管理/角色管理”中分配。

START TRANSACTION;

CREATE TABLE IF NOT EXISTS `s_compensation_log` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `delete_time` datetime NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否删除：1-是 0-否',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `create_by` varchar(32) NOT NULL DEFAULT '' COMMENT '创建者',
    `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `update_by` varchar(32) NOT NULL DEFAULT '' COMMENT '更新者',
    `log_type` varchar(16) NOT NULL DEFAULT 'ITEM' COMMENT '日志类型：JOB-任务汇总 ITEM-业务明细',
    `job_code` varchar(64) NOT NULL DEFAULT '' COMMENT '任务编码',
    `job_name` varchar(64) NOT NULL DEFAULT '' COMMENT '任务名称',
    `run_id` varchar(64) NOT NULL DEFAULT '' COMMENT '单次执行ID',
    `biz_type` varchar(32) NOT NULL DEFAULT '' COMMENT '业务类型',
    `biz_id` varchar(64) NOT NULL DEFAULT '' COMMENT '业务ID',
    `status` varchar(16) NOT NULL DEFAULT 'SUCCESS' COMMENT '状态：SUCCESS-成功 FAILED-失败 SKIPPED-跳过',
    `message` varchar(500) NOT NULL DEFAULT '' COMMENT '执行说明',
    `error_type` varchar(128) NOT NULL DEFAULT '' COMMENT '异常类型',
    `error_detail` text NULL COMMENT '异常详情',
    `cost_ms` bigint NOT NULL DEFAULT 0 COMMENT '耗时毫秒',
    `alert_status` varchar(16) NOT NULL DEFAULT 'NONE' COMMENT '告警状态：NONE-未告警 SENT-已发送 SKIPPED-已抑制',
    `alert_time` datetime NULL DEFAULT NULL COMMENT '告警时间',
    PRIMARY KEY (`id`),
    KEY `idx_comp_job_time` (`job_code`, `create_time`),
    KEY `idx_comp_status_time` (`status`, `create_time`),
    KEY `idx_comp_biz` (`biz_type`, `biz_id`),
    KEY `idx_comp_alert` (`alert_status`, `create_time`)
) ENGINE=InnoDB COMMENT='补偿任务执行日志';

SET @compensation_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 3400 AS UNSIGNED
);

SET @mall_parent_id := (
    SELECT parent_id
    FROM sys_res
    WHERE deleted = 0
      AND component = 'mall/member/index'
    LIMIT 1
);

SET @compensation_sort := (
    SELECT COALESCE(MAX(sort), 0) + 1
    FROM sys_res
    WHERE deleted = 0
      AND parent_id = COALESCE(@mall_parent_id, 27)
);

SET @compensation_res_id := (
    SELECT id
    FROM sys_res
    WHERE deleted = 0
      AND component = 'mall/compensation/index'
    LIMIT 1
);

INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @compensation_seed_id + 1, 2, COALESCE(@mall_parent_id, 27), 0,
       '补偿监控', '', 'compensation', 'mall/compensation/index', 'Monitor',
       0, '', '1', 1, @compensation_sort, '补偿任务日志、告警与实时通知'
WHERE @compensation_res_id IS NULL;

SET @compensation_res_id := (
    SELECT id
    FROM sys_res
    WHERE deleted = 0
      AND component = 'mall/compensation/index'
    LIMIT 1
);

UPDATE sys_res
SET name = '补偿监控',
    path = 'compensation',
    component = 'mall/compensation/index',
    icon = 'Monitor',
    status = '1',
    visible = 1,
    permission = '',
    remark = '补偿任务日志、告警与实时通知',
    update_time = NOW()
WHERE id = @compensation_res_id;

INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @compensation_seed_id + 2, 1, @compensation_res_id, 0
WHERE @compensation_res_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_res
      WHERE deleted = 0
        AND role_id = 1
        AND res_id = @compensation_res_id
        AND mount_id = 0
  );

SET @compensation_api_id := (
    SELECT id
    FROM sys_res
    WHERE deleted = 0
      AND type = 4
      AND permission = 'mall:compensation:query'
    LIMIT 1
);

INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @compensation_seed_id + 3, 4, 0, 0,
       '补偿监控查询接口', 'mall:compensation:query', '', '', '',
       0, '', '1', 1, 10,
       'GET /admin/compensation/query, /stats, /jobOptions, /detail; POST /testAlert'
WHERE @compensation_api_id IS NULL;

SET @compensation_api_id := (
    SELECT id
    FROM sys_res
    WHERE deleted = 0
      AND type = 4
      AND permission = 'mall:compensation:query'
    LIMIT 1
);

INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @compensation_seed_id + 4, 1, @compensation_api_id, 0
WHERE @compensation_api_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_res
      WHERE deleted = 0
        AND role_id = 1
        AND res_id = @compensation_api_id
        AND mount_id = 0
  );

INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @compensation_res_id, @compensation_api_id, 10, '补偿监控页面查询接口'
WHERE @compensation_res_id IS NOT NULL
  AND @compensation_api_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM sys_res_mount
      WHERE deleted = 0
        AND view_res_id = @compensation_res_id
        AND api_res_id = @compensation_api_id
  );

COMMIT;
