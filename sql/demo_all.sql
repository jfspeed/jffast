-- =============================================
-- 示例模块（jffast-demo）：表结构 + 菜单种子 + 示例定时任务
-- =============================================
-- 可选文件：不需要示例模块的部署跳过本文件即可（前端没有「示例模块」目录，其余功能不受影响）。
-- 表结构用 CREATE TABLE IF NOT EXISTS / 表数据用 INSERT IGNORE，可重复执行；
-- ⚠️ 菜单与示例任务刻意用普通 INSERT（不是 INSERT IGNORE）：重复执行 / ID 段冲突时显式报错，
--    避免撞号被静默丢弃而表现为「前端路由缺失、页面全白」。
-- 占用：菜单 200-202/204/205、按钮 211-217/220-223/230-233、
--      示例表 1 / 明细 1-2 / 请假 1、示例任务 1-2（status=0 默认暂停）。
-- ⚠️ 示例任务调用目标 ``demoJobService.*`` 的 Bean 在 jffast-demo 模块里：
--    启用前请确认部署包含该模块，否则任务会每天失败且只写进 sys_job_log。
-- =============================================

SET NAMES utf8mb4;

-- ----------------------------
-- 示例表 demo_example / demo_example_item
-- ----------------------------
CREATE TABLE IF NOT EXISTS `demo_example` (
    `id`              BIGINT          NOT NULL COMMENT '主键ID',
    `title`           VARCHAR(200)    NOT NULL DEFAULT '' COMMENT '标题',
    `content`         TEXT            NULL     COMMENT '内容',
    `description`     VARCHAR(500)    NULL     COMMENT '描述',
    `status`          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `type`            VARCHAR(50)     NULL     COMMENT '类型',
    `priority`        INT             NOT NULL DEFAULT 0 COMMENT '优先级',
    `score`           DECIMAL(5,2)    NULL     COMMENT '评分',
    `quantity`        INT             NULL     COMMENT '数量',
    `price`           DECIMAL(10,2)   NULL     COMMENT '价格',
    `is_recommend`    TINYINT         NOT NULL DEFAULT 0 COMMENT '是否推荐：0-否，1-是',
    `is_deleted`      TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除，1-已删除',
    `sort`            INT             NOT NULL DEFAULT 0 COMMENT '排序',
    `tags`            VARCHAR(500)    NULL     COMMENT '标签（逗号分隔）',
    `email`           VARCHAR(100)    NULL     COMMENT '邮箱',
    `phone`           VARCHAR(20)     NULL     COMMENT '手机号',
    `url`             VARCHAR(500)    NULL     COMMENT '链接地址',
    `icon`            VARCHAR(200)    NULL     COMMENT '图标',
    `image`           VARCHAR(500)    NULL     COMMENT '图片',
    `publish_time`    DATETIME        NULL     COMMENT '发布时间',
    `start_date`      DATE            NULL     COMMENT '开始日期',
    `end_date`        DATE            NULL     COMMENT '结束日期',
    `remark`          TEXT            NULL     COMMENT '备注',
    `version`         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `create_by`       BIGINT          NULL     COMMENT '创建人ID',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`       BIGINT          NULL     COMMENT '更新人ID',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status` (`status`),
    KEY `idx_type` (`type`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='示例表';

-- 默认示例记录：便于用户登录后直接在「示例管理」体验增删改查、状态 switch 切换、图片上传
INSERT IGNORE INTO `demo_example` (`id`, `title`, `content`, `description`, `status`, `type`, `priority`, `score`, `quantity`, `price`, `is_recommend`, `is_deleted`, `sort`, `tags`, `email`, `phone`, `url`, `icon`, `image`, `publish_time`, `start_date`, `end_date`, `remark`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES
(1, '疾风示例数据', '这是一条用于功能验证的默认示例内容。', '默认示例，便于直接体验示例管理的增删改查与状态切换。', 1, 'type_a', 5, 9.50, 100, 199.00, 1, 0, 1, '热门,推荐', 'demo@example.com', '13800000000', 'https://example.com', 'app', '', '2026-09-09 12:00:00', '2026-09-01', '2026-12-31', '由初始化 SQL 写入的默认记录', 1, NOW(), 1, NOW());

-- 明细子表：演示「主表 + 明细」的统一事务保存与 /detail/{id} 回显
CREATE TABLE IF NOT EXISTS `demo_example_item` (
    `id`              BIGINT          NOT NULL COMMENT '主键ID',
    `example_id`      BIGINT          NOT NULL COMMENT '主表ID',
    `product_id`      BIGINT          NULL     COMMENT '物料ID',
    `product_name`    VARCHAR(200)    NULL     COMMENT '物料名称',
    `qty`             INT             NULL     COMMENT '数量',
    `price`           DECIMAL(10,2)   NULL     COMMENT '单价',
    `sort`            INT             NOT NULL DEFAULT 0 COMMENT '排序',
    `create_by`       BIGINT          NULL     COMMENT '创建人ID',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`       BIGINT          NULL     COMMENT '更新人ID',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_example_id` (`example_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='示例明细表';

INSERT IGNORE INTO `demo_example_item` (`id`, `example_id`, `product_id`, `product_name`, `qty`, `price`, `sort`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES
(1, 1, 1001, '示例物料A', 2, 99.50, 0, 1, NOW(), 1, NOW()),
(2, 1, 1002, '示例物料B', 1, 100.00, 1, 1, NOW(), 1, NOW());

-- ----------------------------
-- 请假申请表 demo_leave_application
-- ----------------------------
-- 请假申请表
CREATE TABLE IF NOT EXISTS `demo_leave_application` (
    `id`              BIGINT          NOT NULL COMMENT '主键ID',
    `user_id`         BIGINT          NOT NULL COMMENT '申请人ID',
    `user_name`       VARCHAR(100)    NOT NULL DEFAULT '' COMMENT '申请人姓名',
    `dept_id`         BIGINT          NULL     COMMENT '申请部门ID',
    `leave_type`      VARCHAR(50)     NOT NULL COMMENT '请假类型：annual-年假/sick-事假/personal-病假/maternity-产假/other-其他',
    `start_time`      DATETIME        NOT NULL COMMENT '开始时间',
    `end_time`        DATETIME        NOT NULL COMMENT '结束时间',
    `duration`        DECIMAL(5,1)    NOT NULL COMMENT '请假时长（天）',
    `reason`          VARCHAR(500)    NULL     COMMENT '请假原因',
    `status`          TINYINT         NOT NULL DEFAULT 0 COMMENT '状态：0-待审批/1-已通过/2-已拒绝/3-已撤回',
    `approver_id`     BIGINT          NULL     COMMENT '审批人ID',
    `approver_name`   VARCHAR(100)    NULL     COMMENT '审批人姓名',
    `approve_time`    DATETIME        NULL     COMMENT '审批时间',
    `approve_remark`  VARCHAR(500)    NULL     COMMENT '审批备注',
    -- 本表**不设** is_deleted：Base 未启用逻辑删除（无 @TableLogic，删除为物理删除），
    -- 建一个没人写、没人过滤的死列只会让"表结构 ↔ 实体"对不上账。
    -- 需要逻辑删除的表：自己加 is_deleted 列 + @TableLogic，两者必须同时到位。
    `create_by`       BIGINT          NULL     COMMENT '创建人ID',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`       BIGINT          NULL     COMMENT '更新人ID',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_dept_id` (`dept_id`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='请假申请表';

-- 默认示例记录：登录后请假申请页直接可见（申请人 admin，待审批状态）
INSERT IGNORE INTO `demo_leave_application` (`id`, `user_id`, `user_name`, `dept_id`, `leave_type`, `start_time`, `end_time`, `duration`, `reason`, `status`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES
(1, 1, 'admin', NULL, 'annual', '2026-10-10 09:00:00', '2026-10-11 18:00:00', 2.0, '演示数据：体验请假申请的增删改查与审批流', 0, 1, NOW(), 1, NOW());

-- ----------------------------
-- 租户隔离示例表 demo_tenant_example
--   必须带 tenant_id 且不进租户 ignore-tables，否则看不到隔离效果；
--   Base 下租户拦截默认关闭，本表表现为普通 CRUD。
-- ----------------------------
CREATE TABLE IF NOT EXISTS `demo_tenant_example` (
    `id`              BIGINT          NOT NULL COMMENT '主键ID',
    `tenant_id`       BIGINT          NULL     COMMENT '租户ID（Pro 租户拦截自动填充与过滤）',
    `title`           VARCHAR(200)    NOT NULL DEFAULT '' COMMENT '标题',
    `remark`          VARCHAR(500)    NULL     COMMENT '备注',
    `status`          TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `create_by`       BIGINT          NULL     COMMENT '创建人ID',
    `create_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`       BIGINT          NULL     COMMENT '更新人ID',
    `update_time`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_tenant_id` (`tenant_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='租户隔离示例表';

-- ----------------------------
-- 示例模块菜单
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(200, 0, '示例模块', 2, 'LAYOUT', 'demo', 'M', 1, '', 0, 'view-module', '示例模块目录'),
(201, 200, '示例管理', 1, '/demo/demoExample/index', 'demoExample', 'C', 1, 'demo:example:view', 0, 'view-module', '示例管理菜单'),
(202, 200, '组件示例', 2, '/demo/componentShowcase/index', 'components', 'C', 1, 'demo:components:view', 0, 'code', '组件示例菜单'),
(204, 200, '租户隔离示例', 3, '/demo/demoTenantExample/index', 'demoTenantExample', 'C', 1, 'demo:tenant-example:view', 0, 'building', '租户隔离示例'),
-- 请假申请：后端 LeaveApplicationController 与前端页面都在，此前没有任何菜单入口 ⇒ 功能等于半残
(205, 200, '请假申请', 4, '/demo/leaveApplication/index', 'demoLeaveApplication', 'C', 1, 'demo:leave:view', 0, 'calendar', '请假申请菜单');

-- 示例模块按钮
INSERT INTO `sys_menu` (`id`, `parent_id`, `name`, `sort`, `url`, `path`, `type`, `state`, `perms`, `visible`, `icon`, `remark`) VALUES
(211, 201, '示例查询', 1, '', NULL, 'F', 1, 'demo:example:view', 0, '#', ''),
(212, 201, '示例新增', 2, '', NULL, 'F', 1, 'demo:example:add', 0, '#', ''),
(213, 201, '示例修改', 3, '', NULL, 'F', 1, 'demo:example:update', 0, '#', ''),
(214, 201, '示例删除', 4, '', NULL, 'F', 1, 'demo:example:delete', 0, '#', ''),
-- 导出 / 导入：后端 DemoExampleController 校验这两个权限码，此前种子缺失 ⇒ 普通管理员点了必 403
(216, 201, '示例导出', 5, '', NULL, 'F', 1, 'demo:example:export', 0, '#', ''),
(217, 201, '示例导入', 6, '', NULL, 'F', 1, 'demo:example:import', 0, '#', ''),
(215, 202, '组件示例查看', 1, '', NULL, 'F', 1, 'demo:components:view', 0, '#', ''),
(220, 204, '租户示例查询', 1, '', NULL, 'F', 1, 'demo:tenant-example:view', 0, '#', ''),
(221, 204, '租户示例新增', 2, '', NULL, 'F', 1, 'demo:tenant-example:add', 0, '#', ''),
(222, 204, '租户示例修改', 3, '', NULL, 'F', 1, 'demo:tenant-example:edit', 0, '#', ''),
(223, 204, '租户示例删除', 4, '', NULL, 'F', 1, 'demo:tenant-example:delete', 0, '#', ''),
-- 请假申请按钮：与后端 LeaveApplicationController 的四个权限码逐一对应
(230, 205, '请假查询', 1, '', NULL, 'F', 1, 'demo:leave:view', 0, '#', ''),
(231, 205, '请假新增', 2, '', NULL, 'F', 1, 'demo:leave:add', 0, '#', ''),
(232, 205, '请假修改', 3, '', NULL, 'F', 1, 'demo:leave:edit', 0, '#', ''),
(233, 205, '请假删除', 4, '', NULL, 'F', 1, 'demo:leave:delete', 0, '#', '');

-- ----------------------------
-- 示例定时任务（**两条都默认暂停**）
-- ----------------------------
-- `invoke_target` 格式为「Bean 名.方法名」（带参为 `bean.method(param)`），由 jffast-starter-job
-- 反射调用：`JobInvokeUtil` → `SpringContextHolder.getBean(beanName)` —— **找不到 Bean 就抛
-- NoSuchBeanDefinitionException**，只会写进 `sys_job_log`，不影响服务启动。
-- 这两个目标 Bean 都在 jffast-demo 模块（`cn.jfspeed.demo.service.DemoJobService`）：
--   · `cleanExpiredData()` 无参、只打日志（示例，不做真实清理）
--   · `generateReport(reportType)` 带一个 String 参数
INSERT INTO `sys_job` (`id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `remark`) VALUES
(1, '清理过期数据', 'DEFAULT', 'demoJobService.cleanExpiredData', '0 0 2 * * ?', '3', 0, 0, '示例任务（默认暂停）：启用前请确认部署包含 jffast-demo 模块'),
(2, '生成日报', 'DEFAULT', 'demoJobService.generateReport(daily)', '0 0 6 * * ?', '3', 0, 0, '示例任务（默认暂停）：启用前请确认部署包含 jffast-demo 模块');
