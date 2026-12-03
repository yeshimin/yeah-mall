# 协议版本与同意记录设计（P2-05）

最后更新：2026-12-02
状态：平台作用域与 App 登录/注册同意已实现，待执行 SQL37 与页面验收

## 1. 目标

把当前存放在 `sys_config` 的协议/隐私正文升级为可版本化、可发布/下线、可追溯同意的法律文档模型；项目未发布，不保留旧 `sys_config` 协议键兼容。

首版范围：

- 平台作用域的《服务协议》《隐私政策》《关于我们》三类文档。
- 草稿、发布、下线、立即生效；版本历史就是文档记录本身。
- App 读取当前生效版本；登录/注册成功后记录会员同意。
- 单店独立文档、重大变更重新同意、同意记录导出放到后续阶段。

## 2. 数据模型

`s_legal_document`：

| 字段 | 说明 |
| --- | --- |
| `id` | 雪花主键 |
| `doc_type` | `SERVICE_AGREEMENT` / `PRIVACY_POLICY` / `ABOUT` |
| `scope` | 首版固定 `PLATFORM`，预留 `SHOP` |
| `shop_id` | 平台文档为 0/null；单店文档后续使用 |
| `title` | 文档标题 |
| `content` | 富文本正文，mediumtext |
| `version_no` | 展示版本号，如 `2026.12` |
| `status` | `DRAFT` / `PUBLISHED` / `OFFLINE` |
| `effective_time` | 生效时间 |
| `published_time` | 发布时间 |
| 审计字段 | 沿用 `deleted/delete_time/create_*/update_*` |

唯一键建议 `(scope, shop_id, doc_type, version_no)`。

`s_legal_consent`：

| 字段 | 说明 |
| --- | --- |
| `id` / `member_id` | 主键与会员 |
| `doc_type` | 文档类型 |
| `doc_version_id` / `version_no` | 同意的具体版本 |
| `scope` / `shop_id` | 作用域快照 |
| `app_target` / `terminal` | 平台商城/单店商城、H5/小程序/App |
| `agreed_at` | 同意时间 |
| `ip` / `user_agent` | 审计辅助，需脱敏存储 |
| 审计字段 | 同上 |

唯一键 `(member_id, doc_version_id)` 保证同一会员同一版本幂等。

## 3. `sys:config:public` 放什么

当前 `sys:config:public` 是 Redis 缓存键，保存 `public_access=1` 的系统参数分组 JSON；现有 `app.service-agreement.content`、`app.privacy-policy.content` 是整段正文，所以现在确实会把协议全文放进这个缓存。

目标方案不把长正文放在 `sys:config:public`：

- 正文、版本、状态、生效时间放 `s_legal_document`。
- `sys:config:public` 最多保存“当前版本 ID/版本号/生效时间”这类轻量元数据，或者完全不参与法律文档读取。
- App 通过专用接口读取当前生效文档；可增加独立缓存键 `app:legal:current:{scope}:{docType}`，发布、下线、生效时间变更时显式失效。
- 这样避免 Redis 大 value、系统参数长度限制，也便于版本历史和同意记录。

## 4. 接口

App 公开接口：

- `GET /app/content/legal`：返回当前生效的协议与隐私版本；按 `effective_time <= now` 取最新 `PUBLISHED` 版本。
- `GET /app/content/about`：返回当前生效的关于我们内容。
- 旧 `sys_config` 作为回退：新表无生效版本时继续返回旧配置，避免升级窗口白屏。

App 登录后：

- `POST /app/legal/consent`：提交 `docType/docVersionId/versionNo`，服务端按唯一键幂等写入；需登录。
- 登录和注册共用现有登录接口，服务端根据是否新建会员记录注册事件；同意记录不阻塞登录主流程，但缺失时返回提示标记，前端下次进入时补确认。

后台：

- `GET /admin/legalDocument/list|detail`：`mall:legal:query`
- `POST /admin/legalDocument/save`：`mall:legal:edit`
- `POST /admin/legalDocument/publish|offline`：`mall:legal:publish`
- `POST /admin/legalDocument/delete`：`mall:legal:delete`
- 富文本复用 `RichTextEditor.vue`，正文入库前做服务端 HTML 白名单过滤。
- 菜单与权限沿用 `sys_res`，SQL39 补齐菜单与动作资源；执行后重新登录刷新资源，发布/下线后刷新公开缓存。

## 5. App 读取与同意流程

1. App 启动或进入关于/隐私页时读取生效文档。
2. 登录/注册页展示协议与隐私链接；用户勾选后提交登录。
3. 登录成功后，如果当前生效版本尚未记录同意，调用同意接口并本地记录版本号；失败不阻断登录，但下次进入时重试。
4. 文档发布新版本后，App 对比本地已同意版本，必要时弹出重新确认；首版只做提示，不强制阻断。

## 6. 分阶段落地

阶段一（最小闭环）：

- 平台作用域、三类文档、草稿/发布/下线/生效时间。
- App 读取生效版本，旧配置回退。
- 登录/注册同意记录，唯一键幂等。
- 后台编辑发布页面、HTML 过滤、公开缓存刷新。

阶段二：

- 单店文档与平台继承规则。
- 重大变更强制重新同意。
- 同意记录导出、版本差异对比、定时生效。
- 协议正文的图片/附件引用与存储清理。

## 7. 风险与验收

- `rich-text` 没有天然 XSS 防护。平台维护能降低风险，但不能消除：后台账号被接管、复制粘贴恶意 HTML、富文本编辑器漏洞都可能注入脚本。建议服务端按白名单过滤标签/属性/URL 协议后再入库，H5 端再配合 CSP；不能因为“只有平台能编辑”就完全跳过。
- 发布、下线、生效时间变化必须显式刷新 `sys:config:public` 或独立文档缓存。当前 `sys_config` 的 create/update/delete 是在 Controller 层调用 `DynamicConfigService.refreshCacheSafely()`；新的法律文档表不会自动触发，必须在发布/下线/生效时间更新的事务提交后调用同样的刷新逻辑。
- 单店与平台作用域回退规则必须在接口层固定，不能由前端猜测。
- 同意记录必须带 App 目标与终端，避免平台商城/单店商城记录混淆。
- 验收：后台发布新版本后 App 读取正确版本；同一会员重复同意只保留一条；未登录不能写同意记录；协议页面无空白和循环跳转。