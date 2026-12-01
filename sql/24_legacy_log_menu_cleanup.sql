-- 清理已由统一日志页替代的旧操作日志、登录日志菜单。
-- 可重复执行；执行后重新登录刷新动态菜单。

START TRANSACTION;

SET @legacy_operlog_res_id := (
    SELECT id
    FROM sys_res
    WHERE deleted = 0
      AND component = 'monitor/operlog/index'
    LIMIT 1
);

SET @legacy_logininfor_res_id := (
    SELECT id
    FROM sys_res
    WHERE deleted = 0
      AND component = 'monitor/logininfor/index'
    LIMIT 1
);

DELETE FROM sys_role_res
WHERE res_id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id);

DELETE FROM sys_res_mount
WHERE view_res_id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id)
   OR api_res_id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id);

DELETE FROM sys_res
WHERE id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id);

COMMIT;
