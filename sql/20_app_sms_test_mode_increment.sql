-- App 短信测试模式增量：新增测试模式开关与固定验证码配置。
-- 请人工确认后执行；执行后可在平台后台“系统管理 -> 系统参数”中调整，或重启后端刷新参数缓存。

START TRANSACTION;

SET @sms_test_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 3600 AS UNSIGNED
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @sms_test_seed_id + 1, 'app_auth', 'app.auth.sms-test-code.enabled',
       'App短信测试模式', 'false', 4, '1', 0, 1,
       '开启后跳过真实短信发送，并允许使用固定测试验证码登录；生产环境必须关闭'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'app.auth.sms-test-code.enabled'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @sms_test_seed_id + 2, 'app_auth', 'app.auth.sms-test-code.value',
       'App短信测试验证码', '999999', 1, '1', 0, 2,
       '固定测试验证码，仅在测试模式开启时生效'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'app.auth.sms-test-code.value'
);

COMMIT;

-- 本地联调开启示例（按需手动执行，不要在生产执行）：
-- UPDATE sys_config SET config_value = 'true'
-- WHERE deleted = 0 AND config_key = 'app.auth.sms-test-code.enabled';
--
-- 修改固定验证码示例（按需手动执行）：
-- UPDATE sys_config SET config_value = '888888'
-- WHERE deleted = 0 AND config_key = 'app.auth.sms-test-code.value';
