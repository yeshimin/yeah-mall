-- 清理旧日志菜单与 SmsServiceTests 误生成的 2 条短信 API 日志。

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

SET @legacy_res_ids := (
    SELECT GROUP_CONCAT(id)
    FROM sys_res
    WHERE id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id)
);

SET @sms_test_log_count := (
    SELECT COUNT(*)
    FROM notif_sms_api_log
    WHERE request LIKE '%152****3680%'
);

DELETE FROM sys_role_res
WHERE res_id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id);

DELETE FROM sys_res_mount
WHERE view_res_id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id)
   OR api_res_id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id);

DELETE FROM sys_res
WHERE id IN (@legacy_operlog_res_id, @legacy_logininfor_res_id);

DELETE FROM notif_sms_api_log
WHERE @sms_test_log_count = 2
  AND request LIKE '%152****3680%';

SET @sms_test_log_deleted := ROW_COUNT();

COMMIT;

SELECT
    @legacy_res_ids AS legacy_menu_ids,
    @sms_test_log_count AS matched_sms_test_logs,
    @sms_test_log_deleted AS deleted_sms_test_logs;
