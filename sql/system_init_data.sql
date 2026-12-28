-- =============================================
-- 系统模块初始数据（菜单、角色、用户、权限关联）
-- =============================================

-- 确保导入时客户端以 UTF-8 发送中文，避免 MySQL 5.7（默认 latin1）环境下中文乱码
SET NAMES utf8mb4;

-- ----------------------------
-- 首页菜单
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1, 0, '首页', 0, 'LAYOUT', 'dashboard', 'M', 1, '', 0, 'dashboard', '首页目录'),
(2, 1, '概览', 1, '/dashboard/base/index', 'dashboardBase', 'C', 1, '', 0, 'view-list', '首页概览');

-- ----------------------------
-- 示例模块菜单（已迁出 → sql/demo_all.sql）
-- ----------------------------
-- 菜单 200-202 与按钮 211-215 属于 **jffast-demo 模块**（对应前端页面 jffast-ui/src/pages/demo/**），
-- 已迁到 `sql/demo_all.sql`（**可选执行**：不需要示例模块的部署可跳过该文件，
-- 跳过则前端没有「示例模块」目录，其余功能不受影响）。
-- 迁出原因：**系统模块的初始化数据不应该引用另一个模块的实现**（裁剪掉 demo 模块的部署
-- 没有 demoJobService Bean，却因为这份种子拿到了「默认启用」的示例任务，装完就天天失败）。

-- ----------------------------
-- 系统管理菜单
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1000, 0, '系统管理', 10, 'LAYOUT', 'system', 'M', 1, '', 0, 'setting-1', '系统管理目录'),
(1001, 1000, '用户管理', 1, '/system/user/index', 'systemUser', 'C', 1, 'system:user:view', 0, 'user-circle', '用户管理菜单'),
(1002, 1000, '角色管理', 2, '/system/role/index', 'systemRole', 'C', 1, 'system:role:view', 0, 'usergroup', '角色管理菜单'),
(1003, 1000, '菜单管理', 3, '/system/menu/index', 'systemMenu', 'C', 1, 'system:menu:view', 0, 'view-list', '菜单管理菜单'),
(1004, 1000, '部门管理', 4, '/system/dept/index', 'systemDept', 'C', 1, 'system:dept:view', 0, 'sitemap', '部门管理菜单'),
(1005, 1000, '字典管理', 5, '/system/dict/index', 'systemDict', 'C', 1, 'system:dict:view', 0, 'book', '字典管理菜单'),
(1006, 1000, '日志管理', 6, '/system/log/index', 'systemLog', 'C', 1, 'system:log:view', 0, 'rollfront', '日志管理菜单'),
(1008, 1000, '代码生成', 8, '/system/codegen/index', 'systemCodegen', 'C', 1, 'system:codegen:view', 0, 'code', '代码生成器'),
(1009, 1000, '通知管理', 9, '/system/notification/index', 'systemNotification', 'C', 1, 'system:notification:view', 0, 'notification', '通知管理菜单');

-- 代码生成按钮（权限位）
-- 缺 F 行的后果（2026-10-14 复核）：超管的 permissions 只由 F 型菜单的 perms 组成
-- （LoginUtil.getPermList 对角色 1 的特殊分支），而前端路由守卫校验 meta.perm
-- （system:codegen:view）→ 菜单点开即被打回 404；CodeGenController 的生成类接口
-- 也需要 system:codegen:generate 才能被非超管角色授权。
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2310, 1008, '生成器查询', 1, '', NULL, 'F', 1, 'system:codegen:view', 0, '#', '代码生成页面访问（查询 / 预览类接口）'),
(2311, 1008, '执行生成', 2, '', NULL, 'F', 1, 'system:codegen:generate', 0, '#', '执行代码生成（生成类接口）');

-- 租户管理菜单（开源版多租户基线，仅超级管理员可访问）
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1018, 1000, '租户管理', 18, '/system/tenant/index', 'systemTenantManage', 'C', 1, 'system:tenant:view', 0, 'usergroup', '租户管理菜单');
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2701, 1018, '租户查询', 1, '', NULL, 'F', 1, 'system:tenant:view', 0, '#', ''),
(2702, 1018, '租户新增', 2, '', NULL, 'F', 1, 'system:tenant:add', 0, '#', ''),
(2703, 1018, '租户修改', 3, '', NULL, 'F', 1, 'system:tenant:update', 0, '#', ''),
(2704, 1018, '租户删除', 4, '', NULL, 'F', 1, 'system:tenant:delete', 0, '#', '');

-- 定时任务菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1010, 1000, '定时任务', 10, '/system/job/index', 'systemJob', 'C', 1, 'system:job:view', 0, 'time', '定时任务管理');

-- 定时任务按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1901, 1010, '任务查询', 1, '', NULL, 'F', 1, 'system:job:view', 0, '#', ''),
(1902, 1010, '任务新增', 2, '', NULL, 'F', 1, 'system:job:add', 0, '#', ''),
(1903, 1010, '任务修改', 3, '', NULL, 'F', 1, 'system:job:update', 0, '#', ''),
(1904, 1010, '任务删除', 4, '', NULL, 'F', 1, 'system:job:delete', 0, '#', ''),
(1905, 1010, '任务执行', 5, '', NULL, 'F', 1, 'system:job:trigger', 0, '#', ''),
(1906, 1010, '日志清空', 6, '', NULL, 'F', 1, 'system:job:log:clean', 0, '#', '');

-- 参数配置菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1007, 1000, '参数配置', 7, '/system/config/index', 'systemConfig', 'C', 1, 'system:config:view', 0, 'tools', '参数配置菜单');

-- 参数配置按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1701, 1007, '参数查询', 1, '', NULL, 'F', 1, 'system:config:view', 0, '#', ''),
(1702, 1007, '参数新增', 2, '', NULL, 'F', 1, 'system:config:add', 0, '#', ''),
(1703, 1007, '参数修改', 3, '', NULL, 'F', 1, 'system:config:update', 0, '#', ''),
(1704, 1007, '参数删除', 4, '', NULL, 'F', 1, 'system:config:delete', 0, '#', '');

-- ----------------------------
-- 初始参数配置数据
-- ----------------------------
INSERT INTO `sys_config` (`id`, `config_name`, `config_key`, `config_value`, `system_builtin`, `remark`) VALUES
(1, '系统名称', 'system.name', '疾风框架', 1, '系统内置参数，展示于页面标题/侧边栏'),
(2, '是否开启上传拦截', 'system.upload.intercept', 'true', 1, '系统内置参数，示例参数');
-- 在线用户菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1011, 1000, '在线用户', 11, '/system/online/index', 'systemOnline', 'C', 1, 'system:online:view', 0, 'user-circle', '在线用户菜单');

-- 在线用户按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2001, 1011, '在线查询', 1, '', NULL, 'F', 1, 'system:online:view', 0, '#', ''),
(2002, 1011, '强制下线', 2, '', NULL, 'F', 1, 'system:online:kick', 0, '#', '');

-- 用户管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1101, 1001, '用户查询', 1, '', NULL, 'F', 1, 'system:user:view', 0, '#', ''),
(1102, 1001, '用户新增', 2, '', NULL, 'F', 1, 'system:user:add', 0, '#', ''),
(1103, 1001, '用户修改', 3, '', NULL, 'F', 1, 'system:user:update', 0, '#', ''),
(1104, 1001, '用户删除', 4, '', NULL, 'F', 1, 'system:user:delete', 0, '#', ''),
(1105, 1001, '重置密码', 5, '', NULL, 'F', 1, 'system:user:resetPassword', 0, '#', ''),
(1106, 1001, '解锁账号', 6, '', NULL, 'F', 1, 'system:user:unlock', 0, '#', '');

-- 角色管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1201, 1002, '角色查询', 1, '', NULL, 'F', 1, 'system:role:view', 0, '#', ''),
(1202, 1002, '角色新增', 2, '', NULL, 'F', 1, 'system:role:add', 0, '#', ''),
(1203, 1002, '角色修改', 3, '', NULL, 'F', 1, 'system:role:update', 0, '#', ''),
(1204, 1002, '角色删除', 4, '', NULL, 'F', 1, 'system:role:delete', 0, '#', '');

-- 菜单管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1301, 1003, '菜单查询', 1, '', NULL, 'F', 1, 'system:menu:view', 0, '#', ''),
(1302, 1003, '菜单新增', 2, '', NULL, 'F', 1, 'system:menu:add', 0, '#', ''),
(1303, 1003, '菜单修改', 3, '', NULL, 'F', 1, 'system:menu:update', 0, '#', ''),
(1304, 1003, '菜单删除', 4, '', NULL, 'F', 1, 'system:menu:delete', 0, '#', '');

-- 部门管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1401, 1004, '部门查询', 1, '', NULL, 'F', 1, 'system:dept:view', 0, '#', ''),
(1402, 1004, '部门新增', 2, '', NULL, 'F', 1, 'system:dept:add', 0, '#', ''),
(1403, 1004, '部门修改', 3, '', NULL, 'F', 1, 'system:dept:update', 0, '#', ''),
(1404, 1004, '部门删除', 4, '', NULL, 'F', 1, 'system:dept:delete', 0, '#', '');

-- 字典管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1501, 1005, '字典查询', 1, '', NULL, 'F', 1, 'system:dict:view', 0, '#', ''),
(1502, 1005, '字典新增', 2, '', NULL, 'F', 1, 'system:dict:add', 0, '#', ''),
(1503, 1005, '字典修改', 3, '', NULL, 'F', 1, 'system:dict:update', 0, '#', ''),
(1504, 1005, '字典删除', 4, '', NULL, 'F', 1, 'system:dict:delete', 0, '#', '');

-- 日志管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1601, 1006, '日志查询', 1, '', NULL, 'F', 1, 'system:log:view', 0, '#', ''),
(1602, 1006, '日志清理', 2, '', NULL, 'F', 1, 'system:log:delete', 0, '#', '清理历史操作日志（后端 SysLogController#clean 校验此权限；缺这一行则普通管理员永远无法被授予该权限）');

-- 通知管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1801, 1009, '通知查询', 1, '', NULL, 'F', 1, 'system:notification:view', 0, '#', ''),
(1802, 1009, '通知新增', 2, '', NULL, 'F', 1, 'system:notification:add', 0, '#', ''),
(1803, 1009, '通知修改', 3, '', NULL, 'F', 1, 'system:notification:update', 0, '#', ''),
(1804, 1009, '通知删除', 4, '', NULL, 'F', 1, 'system:notification:delete', 0, '#', ''),
(1805, 1009, '通知发送', 5, '', NULL, 'F', 1, 'system:notification:send', 0, '#', ''),
(1806, 1009, '模板查询', 6, '', NULL, 'F', 1, 'system:notification:template:view', 0, '#', ''),
(1807, 1009, '模板新增', 7, '', NULL, 'F', 1, 'system:notification:template:add', 0, '#', ''),
(1808, 1009, '模板修改', 8, '', NULL, 'F', 1, 'system:notification:template:edit', 0, '#', ''),
(1809, 1009, '模板删除', 9, '', NULL, 'F', 1, 'system:notification:template:delete', 0, '#', '');

-- ----------------------------
-- 系统监控菜单（后端 SysMonitorController：/sys/monitor）
-- 页面与路由均已存在（jffast-ui/src/pages/system/monitor/index.vue），此前缺菜单种子 ⇒ 无入口
-- 段位说明：1012/1013/1014 与 21xx/22xx/23xx 已被岗位 / 异步任务 / 文件三个模块
-- 占用（现同在本文件与 system_sql.sql 中，均用 INSERT IGNORE 导入）——撞号时**后导入的一方被静默丢弃**，
-- 表现为菜单永久缺失且没有任何报错。故本文件的三个新页面用 1015-1017，按钮用 24xx-26xx。
-- 存量库若已按旧号导入过（系统监控=1012 等），手工把这三段改到新号，再重跑 system_init_data.sql
-- 补回被丢弃的三个模块菜单。
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1015, 1000, '系统监控', 15, '/system/monitor/index', 'systemMonitor', 'C', 1, 'system:monitor:view', 0, 'chart-bubble', '系统监控菜单');

-- 系统监控按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2401, 1015, '监控查看', 1, '', NULL, 'F', 1, 'system:monitor:view', 0, '#', '');

-- ----------------------------
-- 缓存管理菜单（后端 SysCacheController：/sys/cache）
-- 页面与路由均已存在（jffast-ui/src/pages/system/cache/index.vue），此前缺菜单种子 ⇒ 无入口
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1016, 1000, '缓存管理', 16, '/system/cache/index', 'systemCache', 'C', 1, 'system:cache:view', 0, 'folder-open', '缓存管理菜单');

-- 缓存管理按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2501, 1016, '缓存查询', 1, '', NULL, 'F', 1, 'system:cache:view', 0, '#', ''),
(2502, 1016, '缓存删除', 2, '', NULL, 'F', 1, 'system:cache:delete', 0, '#', '');

-- ----------------------------
-- OAuth2 接入配置菜单（后端 OAuth2ClientConfigController：/oauth2/client/config）
-- 页面与路由均已存在（jffast-ui/src/pages/system/oauth2-client/index.vue），此前缺菜单种子 ⇒ 无入口
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1017, 1000, 'OAuth2接入配置', 17, '/system/oauth2-client/index', 'systemOAuth2Client', 'C', 1, 'system:oauth2client:view', 0, 'link', 'OAuth2客户端接入配置菜单');

-- OAuth2 接入配置按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2601, 1017, '接入查询', 1, '', NULL, 'F', 1, 'system:oauth2client:view', 0, '#', ''),
(2602, 1017, '接入新增', 2, '', NULL, 'F', 1, 'system:oauth2client:add', 0, '#', ''),
(2603, 1017, '接入修改', 3, '', NULL, 'F', 1, 'system:oauth2client:update', 0, '#', ''),
(2604, 1017, '接入删除', 4, '', NULL, 'F', 1, 'system:oauth2client:delete', 0, '#', ''),
-- 读取第三方 access token：敏感权限，默认不授予（后端 OAuth2ClientConfigController#token 校验此权限；
-- 缺这一行则该端点对普通管理员永远不可达，application.yml 里「持有者即可批量导出接入方凭据」的说明也会落空）
(2605, 1017, '读取接入凭据', 5, '', NULL, 'F', 1, 'system:oauth2client:token', 0, '#', '读取第三方 access token（敏感，建议仅授予可信管理员）');

-- ----------------------------
-- 超级管理员角色（ID=1 与 BaseConstant.ROLE_ID_SUPER_ADMIN_LONG 一致）
-- ----------------------------
INSERT INTO `sys_role` (`id`, `tenant_id`, `role_key`, `role_name`, `is_open`, `data_scope`, `remark`) VALUES
(1, 0, 'super_admin', '超级管理员', 1, 1, '超级管理员，拥有所有权限');

-- 普通角色
INSERT INTO `sys_role` (`id`, `tenant_id`, `role_key`, `role_name`, `is_open`, `data_scope`, `remark`) VALUES
(2, 0, 'common', '普通用户', 1, 4, '普通用户，仅本人数据');

-- ----------------------------
-- 超级管理员用户（此行为占位密码 "admin"，启动时由 DataInitializer 替换为
-- jffast.system.init-password 的加密值；未配置时默认 test1234，prod 必须显式注入）
-- ----------------------------
INSERT INTO `sys_user` (`id`, `tenant_id`, `user_name`, `real_name`, `nick_name`, `dept_id`, `password`, `salt`, `avatar`, `phone`, `email`, `state`, `role_id`, `login_date`, `update_pwd_time`) VALUES
(1, NULL, 'admin', '管理员', '超级管理员', NULL, 'admin', NULL, NULL, NULL, NULL, 1, '1', NULL, NULL);

-- ----------------------------
-- 超级管理员 - 用户角色关联
-- ----------------------------
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- ----------------------------
-- 超级管理员无需角色菜单关联（通过 orRole = BaseConstant.ROLE_SUPER_ADMIN 自动拥有所有权限）
-- 普通角色如需分配菜单权限，在此添加 sys_role_menu 关联记录
-- ----------------------------

-- ----------------------------
-- 安全设置初始数据
-- ----------------------------
INSERT INTO `sys_safe` (`id`, `pwd_cycle`, `pwd_login_limit`, `idle_time_setting`) VALUES
(1, 0, 0, 0);

-- ----------------------------
-- 定时任务初始数据
-- ----------------------------
-- ⚠️ 这里**只放系统模块自身的任务**。
-- 示例任务（`demoJobService.cleanExpiredData` / `demoJobService.generateReport(daily)`）属于
-- **jffast-demo 模块**，见 `sql/demo_all.sql`，且**两条都默认 status=0（暂停）**：
--   · 若旧种子设成 status=1 启用，而部署未包含 `demoJobService` Bean
--     ⇒ 装完就「每天 02:00 失败一条/两条」，且只写进 `sys_job_log`、服务日志无痕。
--   · 想体验示例任务：先执行 `sql/demo_all.sql`，再到「系统管理 → 定时任务」点启用
--     （启用前确认部署包含 jffast-demo 模块）。

-- =============================================
-- 模块菜单种子（岗位 / 异步任务 / 文件 / 工作流 / 通知模板）
-- =============================================
-- ----------------------------
-- 岗位管理菜单（页面 id=1012，按钮 id=2101-2104，parent=1000 系统管理）
-- ----------------------------
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1012, 1000, '岗位管理', 12, '/system/post/index', 'systemPost', 'C', 1, 'system:post:view', 0, 'user-list', '岗位管理菜单');

INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2101, 1012, '岗位查询', 1, '', NULL, 'F', 1, 'system:post:view', 0, '#', ''),
(2102, 1012, '岗位新增', 2, '', NULL, 'F', 1, 'system:post:add', 0, '#', ''),
(2103, 1012, '岗位修改', 3, '', NULL, 'F', 1, 'system:post:update', 0, '#', ''),
(2104, 1012, '岗位删除', 4, '', NULL, 'F', 1, 'system:post:delete', 0, '#', '');

-- ----------------------------
-- 异步任务菜单（页面 id=1013，按钮 id=2201-2203，parent=1000 系统管理）
-- ----------------------------
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1013, 1000, '异步任务', 13, '/system/task/index', 'systemTask', 'C', 1, 'system:task:view', 0, 'layers', '异步任务菜单');

INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2201, 1013, '任务下载', 1, '', NULL, 'F', 1, 'system:task:download', 0, '#', ''),
(2202, 1013, '任务删除', 2, '', NULL, 'F', 1, 'system:task:delete', 0, '#', ''),
-- 任务查询：路由守卫 meta.perm=system:task:view 依赖该 F 行（超管的 permissions 只由 F 行组成，缺则菜单打回 404）
(2203, 1013, '任务查询', 3, '', NULL, 'F', 1, 'system:task:view', 0, '#', '');

-- ----------------------------
-- 文件管理菜单（页面 id=1014，按钮 id=2301-2303，parent=1000 系统管理）
-- ----------------------------
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(1014, 1000, '文件管理', 14, '/system/file/index', 'systemFile', 'C', 1, 'system:file:view', 0, 'file', '文件管理菜单');

INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(2301, 1014, '文件查询', 1, '', NULL, 'F', 1, 'system:file:view', 0, '#', ''),
(2302, 1014, '文件下载', 2, '', NULL, 'F', 1, 'system:file:download', 0, '#', ''),
(2303, 1014, '文件删除', 3, '', NULL, 'F', 1, 'system:file:delete', 0, '#', '');

-- ----------------------------
-- 工作流菜单（id 段：3000-3099，2026-09-22 定；type: M=目录, C=菜单, F=按钮）
--   ⚠️ 分配新段前先查 sys_menu 实际占用，别按「看起来没人用」拍脑袋：
--   本段曾连撞两次（1500-1599 撞字典管理按钮 1501-1504；2000-2099 撞在线用户按钮
--   2001/2002），主键冲突导致「流程分类 / 流程定义」菜单缺失 → 前端动态路由少两条 →
--   无限重定向、页面整片空白。常见占用：1000-1011 / 1101-1106 / 1201-1204 / 1301-1304 /
--   1401-1404 / 1501-1504 / 1601 / 200-233 / 3000-3099 / 9000-9033。
-- ----------------------------
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(3000, 0, '工作流管理', 15, 'LAYOUT', 'flow', 'M', 1, '', 0, 'precise-monitor', '工作流管理目录'),
(3001, 3000, '流程分类', 1, '/flow/category/index', 'flowCategory', 'C', 1, 'flow:category:view', 0, 'folder', '流程分类管理'),
(3002, 3000, '流程定义', 2, '/flow/definition/index', 'flowDefinition', 'C', 1, 'flow:process:view', 0, 'file-paste', '流程定义管理'),
(3003, 3000, '流程实例', 3, '/flow/instance/index', 'flowInstance', 'C', 1, 'flow:process:view', 0, 'play-circle', '运行中流程实例'),
(3004, 3000, '待办任务', 4, '/flow/task/todo', 'flowTaskTodo', 'C', 1, 'flow:task:view', 0, 'calendar', '我的待办任务'),
(3005, 3000, '已办任务', 5, '/flow/task/done', 'flowTaskDone', 'C', 1, 'flow:task:view', 0, 'check-circle', '我的已办任务'),
(3006, 3000, '流程设计器', 6, '/flow/designer/index', 'flowDesigner', 'C', 1, 'flow:process:deploy', 0, 'edit-2', 'BPMN 在线设计器');

-- 流程分类按钮
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(3011, 3001, '分类查询', 1, '', NULL, 'F', 1, 'flow:category:view', 0, '#', ''),
(3012, 3001, '分类新增', 2, '', NULL, 'F', 1, 'flow:category:add', 0, '#', ''),
(3013, 3001, '分类修改', 3, '', NULL, 'F', 1, 'flow:category:update', 0, '#', ''),
(3014, 3001, '分类删除', 4, '', NULL, 'F', 1, 'flow:category:delete', 0, '#', '');

-- 流程定义按钮
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(3021, 3002, '流程部署', 1, '', NULL, 'F', 1, 'flow:process:deploy', 0, '#', ''),
(3022, 3002, '流程挂起', 2, '', NULL, 'F', 1, 'flow:process:deploy', 0, '#', ''),
(3023, 3002, '流程激活', 3, '', NULL, 'F', 1, 'flow:process:deploy', 0, '#', ''),
(3024, 3002, '流程删除', 4, '', NULL, 'F', 1, 'flow:process:deploy', 0, '#', ''),
-- 查询按钮：与「异步任务」菜单的「任务查询」(2203) 同因——超管的按钮权限集只由 F 行组成
-- （SysMenuService.listAllBtnPerm 过滤 type='F'），只在 C 行上挂码时该码没有可授予的按钮形态。
(3025, 3002, '流程定义查询', 5, '', NULL, 'F', 1, 'flow:process:view', 0, '#', '');

-- 流程实例按钮
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(3031, 3003, '发起流程', 1, '', NULL, 'F', 1, 'flow:process:start', 0, '#', ''),
(3032, 3003, '取消实例', 2, '', NULL, 'F', 1, 'flow:process:cancel', 0, '#', '');

-- 任务按钮
INSERT IGNORE INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(3041, 3004, '签收任务', 1, '', NULL, 'F', 1, 'flow:task:claim', 0, '#', ''),
(3042, 3004, '审批任务', 2, '', NULL, 'F', 1, 'flow:task:complete', 0, '#', ''),
(3043, 3004, '转办任务', 3, '', NULL, 'F', 1, 'flow:task:delegate', 0, '#', ''),
(3044, 3004, '任务查询', 4, '', NULL, 'F', 1, 'flow:task:view', 0, '#', '');

-- ----------------------------
-- 默认流程分类数据
-- ----------------------------
INSERT IGNORE INTO `wf_category` (`id`, `category_code`, `category_name`, `sort`, `status`, `remark`) VALUES
(1, 'leave', '请假流程', 1, 0, '员工请假审批'),
(2, 'expense', '报销流程', 2, 0, '费用报销审批'),
(3, 'procurement', '采购流程', 3, 0, '采购申请审批');

-- 插入默认分组（分组仍是平台级全局目录，不随租户隔离）
INSERT IGNORE INTO `sys_notification_template_group` (`id`, `name`, `code`, `description`, `status`, `sort`, `create_by`, `create_time`) VALUES
(1, '系统通知', 'system', '系统级通知模板', 1, 1, 1, NOW()),
(2, '业务通知', 'business', '业务级通知模板', 1, 2, 1, NOW()),
(3, '审批通知', 'approval', '审批相关通知模板', 1, 3, 1, NOW());

-- 插入默认模板（tenant_id=0 为平台默认模板）
INSERT IGNORE INTO `sys_notification_template` (`id`, `tenant_id`, `group_id`, `name`, `code`, `title_template`, `content_template`, `type`, `level`, `status`, `create_by`, `create_time`) VALUES
(1, 0, 1, '系统公告', 'system_announce', '${title}', '${content}', 'system', 'info', 1, 1, NOW()),
(2, 0, 1, '密码到期提醒', 'password_expire', '密码到期提醒', '您的密码将于 ${expireDate} 到期，请及时修改。', 'system', 'warning', 1, 1, NOW()),
(3, 0, 3, '请假审批', 'leave_approval', '${userName} 的请假申请', '${userName} 申请 ${leaveType} ${duration} 天，请审批。', 'biz', 'info', 1, 1, NOW());

-- 默认租户（开源版多租户基线：平台超级管理员 tenant_id 为 NULL，租户内用户归属此租户）
INSERT IGNORE INTO `sys_tenant`
    (`id`, `tenant_name`, `tenant_code`, `status`, `remark`, `create_by`, `create_time`)
VALUES (1, '默认租户', 'default', 1, '开源版内置默认租户，禁止删除', 1, NOW());

-- 存量迁移（幂等）：把平台默认模板（tenant_id=0）克隆到每个启用租户。
-- 不克隆则移除忽略清单后，原有全局模板对任何租户都不可见（等于老数据丢失）。
-- 新增租户时同样需要执行本段（或在租户上下文中导入默认模板），否则新租户看不到默认模板。
INSERT INTO `sys_notification_template`
    (`id`, `tenant_id`, `group_id`, `name`, `code`, `title_template`, `content_template`,
     `type`, `level`, `recipient_type`, `status`, `remark`, `create_by`, `create_time`)
SELECT UUID_SHORT(), t.`id`, s.`group_id`, s.`name`, s.`code`, s.`title_template`, s.`content_template`,
       s.`type`, s.`level`, s.`recipient_type`, s.`status`, s.`remark`, s.`create_by`, s.`create_time`
FROM `sys_tenant` t
JOIN `sys_notification_template` s ON s.`tenant_id` = 0
WHERE t.`status` = 1
  AND NOT EXISTS (
      SELECT 1 FROM `sys_notification_template` x
      WHERE x.`tenant_id` = t.`id` AND x.`code` = s.`code`
  );
