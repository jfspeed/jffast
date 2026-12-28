# 🌪️ 疾风 (jffast)

> 极速开发，如风而至 —— 基于 Spring Boot 的一站式后台管理框架

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen)
![JDK](https://img.shields.io/badge/JDK-21-orange)
![MyBatis-Plus](https://img.shields.io/badge/MyBatis%20Plus-3.5.16-blue)
![Sa-Token](https://img.shields.io/badge/Sa--Token-1.46.0-red)
![License](https://img.shields.io/badge/License-Apache%202.0-blue)

[快速上手](docs/quickstart.md) · [快速开始](#-快速开始) · [功能特性](#-功能特性) · [模块说明](#-模块说明) · [配置指南](#-配置指南) · [开发示例](#-开发示例) · [部署指南](deploy/README.md) · [开发规范](docs/开发规范.md)

---

## 🌟 项目简介

疾风（jffast）是一套**开箱即用**的企业级快速开发框架，采用「**可插拔 Starter**」设计，每个功能模块独立封装，按需引入，零配置即可生效。

### 为什么选择疾风？

| 特性                  | 说明                                                     |
| ------------------- | ------------------------------------------------------ |
| 🧩 **可插拔 Starter**  | 12 个独立 Starter，引入即用，不需要的不引入                            |
| 📐 **约定优于配置**       | 统一 CRUD 路径、分页参数、响应格式，团队零沟通成本                           |
| 🔒 **安全内建**         | RSA 加密 + BCrypt 存储 + XSS 过滤 + 接口限流 + 分布式锁              |
| ⚡ **极速开发**          | BaseEntity + BaseService + BaseController 三件套，5 分钟一个模块 |
| 🎨 **前端工厂模式**       | createCrud + useTable + useForm，一个模块 2 个文件搞定           |

### 与同类框架对比

| 特性               |   疾风 jffast  |     RuoYi-Vue     | RuoYi-Vue-Plus |      Pig     |    JeecgBoot    |
| ---------------- | :----------: | :---------------: | :------------: | :----------: | :-------------: |
| Spring Boot 4.x |   ✅ 4.1.1    |     ✅ 4.x 分支¹     |    ✅ 3.5.14    |   ✅ 3.5.12   |    ✅ 3.x 分支²    |
| JDK 21 + 虚拟线程    |       ✅      |      ❌ (17+)      |        ✅       |    ❌ (17)    |      ❌ (17)     |
| 可插拔 Starter      |       ✅      |         ❌         |        ✅       |       ✅      |        ❌        |
| 前端 CRUD 工厂       | ✅ createCrud |         ❌         |        ❌       |       ❌      |      ✅ 低代码      |
| 轻量级认证            |  ✅ Sa-Token  | ❌ Spring Security |   ✅ Sa-Token   |   ❌ OAuth2   |     ❌ Shiro     |
| 多租户字段隔离⁵          | ⚙️ 基础内建⁵ |         ❌³        |        ✅       |       ✅      |        ✅        |
| 数据权限             |     ✅ 5级     |        ✅ 5级       |      ✅ 5级      |       ✅      |        ✅        |
| 开源协议             | ✅ Apache 2.0 |       ✅ MIT       |  ✅ Apache 2.0  | ✅ Apache 2.0 |    ⚠️ 含商业限制⁴    |
| 代码生成             |    ✅ 开源版内置   |      ✅ 开源版内置      |     ✅ 开源版内置    |    ✅ 开源版内置   |      ✅ 低代码      |
| 前端框架             | TDesign Vue3 |    Element Plus   |  Element Plus  | Element Plus | Ant Design Vue3 |

¹ RuoYi-Vue master 分支已升级 Spring Boot 4.x，同时维护 2.x/3.x 分支；² JeecgBoot 主分支仍为 Spring Boot 2.x，3.x 为独立分支；³ RuoYi 原版无多租户，Plus 版才有；⁴ JeecgBoot 开源版可商用，但存在商业版分支及授权限制；⁵ 本开源版已内建可用的多租户基础基线：`sys_tenant` 表与默认租户种子、`tenant_id` 字段、`jffast.mybatis.tenant.*` 配置（默认开启）、MyBatis-Plus 租户行拦截器与自动填充/更新写入保护、`TenantScopeBridge` 上下文契约、`X-Tenant-Id` 超管切换过滤器、超级管理员租户管理页面与基础生命周期校验（存在/启用/未到期），以及配置/字典缓存键、文件签名、通知模板查询、异步任务和 Quartz 的租户处理与单测；共享库存量行隔离，不含按租户独立库/Schema、账号配额计费或全链路异步自动传播，后台线程需通过 `TenantScopeBridge` 显式挂载上下文。

---

## 📦 功能特性

### 系统截图

| 登录页 | 仪表盘 |
| :-: | :-: |
| ![登录页](docs/images/login.png) | ![仪表盘](docs/images/dashboard.png) |

| 用户管理 | 角色管理 |
| :--: | :--: |
| ![用户管理](docs/images/system-user.png) | ![角色管理](docs/images/system-role.png) |

| 菜单管理 | 部门管理 |
| :--: | :--: |
| ![菜单管理](docs/images/system-menu.png) | ![部门管理](docs/images/system-dept.png) |

| 操作日志 | 代码生成 |
| :--: | :--: |
| ![操作日志](docs/images/system-log.png) | ![代码生成](docs/images/codegen.png) |

| 定时任务 |
| :--: |
| ![定时任务](docs/images/job.png) |

### 后端功能

- ✅ **认证登录** — Sa-Token 轻量级认证，支持多端登录、Token 续期
- ✅ **RBAC 权限** — 用户/角色/菜单/按钮四级权限控制
- ✅ **用户管理** — 用户 CRUD、密码管理、头像上传
- ✅ **角色管理** — 角色 CRUD、权限分配
- ✅ **菜单管理** — 树形菜单、按钮权限
- ✅ **部门管理** — 树形部门结构
- ✅ **岗位管理** — 岗位 CRUD、岗位编码唯一校验
- ✅ **字典管理** — 字典类型 + 字典项
- ✅ **操作日志** — @SLog 注解自动记录操作，支持日志级别筛选和清理
- ✅ **接口文档** — springdoc-openapi 自动生成
- ✅ **XSS 过滤** — 可配置排除 URL
- ✅ **TraceId 链路** — MDC 传递，日志追踪
- ✅ **文件上传** — 本地 / MinIO / 阿里云 OSS / 腾讯云 COS 多云可切换，支持文件类型白名单和大小限制
- ✅ **文件管理** — 上传记录自动登记（`sys_file`）、分页查询 / 下载 / 批量删除
- ✅ **Excel 导入导出** — FastExcel，用户/日志导入导出、导入模板下载、异步导入导出
- ✅ **异步任务** — 导入/导出任务进度跟踪、结果文件下载、失败明细（`sys_task`）
- ✅ **通知通道** — 站内信 + 邮件/短信通道（邮件走 `spring.mail`，短信走 HTTP 网关）
- ✅ **接口限流** — @RateLimit 令牌桶算法（Resilience4j），配置见 [`docs/api-rate-limiting.md`](docs/api-rate-limiting.md)
- ✅ **分布式锁** — @DistributedLock Redis 锁
- ✅ **防重复提交** — @Idempotent 注解，已接线各保存类接口
- ✅ **多数据源** — @DS 注解动态切换数据源（`jffast.datasource.dynamic.*`，默认关闭）
- ✅ **密码安全** — 前端 RSA 加密 + 后端 BCrypt 存储
- ✅ **防暴力破解** — 登录失败计数 + 账号锁定（默认 15 分钟自动解锁，严格模式 30 分钟，支持管理员手动解锁）
- ✅ **代码生成器** — 可视化代码生成，根据表结构自动生成前后端 CRUD 代码
- ✅ **定时任务** — Quartz 调度引擎，支持任务 CRUD/暂停/恢复/立即执行/执行日志
- ✅ **工作流引擎** — Flowable 8 BPMN 2.0，支持流程部署/发起/审批/历史，审批人 SPI 解析（user/role/dept/initiator），代码模式设计器
- ✅ **国际化** — 框架级消息国际化（Accept-Language / `MessageUtil`）；页面文案以中英词典逐步覆盖，非全量硬编码替换
- ✅ **系统监控** — JVM/OS/磁盘实时监控接口
- ✅ **缓存管理** — Redis 信息查看、缓存键值管理

**工作流**：`jffast-starter-flowable` 由 `jffast.flow.enabled` 开关控制（默认开启）；能力、表结构、接口与配置见 [`docs/flowable.md`](docs/flowable.md)。

**关于验证码**：登录验证码按失败次数自动启用——同一账号连续输错 2 次后，登录页自动出现图形验证码（`/sys/needCaptcha` 判定 + `/sys/getCode` 取图），无需额外配置。

**文件存储已知限制（`jffast-starter-file`）**：本地存储上传路径强制追加时间戳子目录（落盘路径不可精确预测，需要确定性路径请自建 `XxxFileService`）；`delete()` 仅支持单文件；本地存储根目录 `jffast.file.storage.local.path` 决定上传根与文件读取路径。

**文件访问边界**：`/upload/**` 不提供静态直读。所有上传统一登记 `sys_file`（fail-closed：登记失败即删除已落盘文件），读取只有两种受控方式——管理页受控下载 `GET /sys/file/download/{id}`（登录 + 归属校验）与图片直显签名 URL `GET /sys/file/view/{token}`（短期 HMAC 签名，TTL 900s，匿名白名单）。文件引用统一用稳定引用 `file:{id}`，前端经 `/sys/file/signed-url/{id}` 换发签名地址。

**数据权限 / 社交账号绑定边界（Base）**：Base 内置 **5 级**数据权限（全部 / 本级及下 / 本级 / 仅本人 / 自定义，`@DataPermission` 注解触发；拦截器由 `jffast.mybatis.data-scope.enabled` 控制，缺省即装配）与 GitHub/Gitee/Microsoft 个人 OAuth2 **账号绑定**（授权跳转 / 回调 / 绑定 / 解绑已内置；本框架不提供「凭社交账号直接登录」——那一步需要你在绑定关系之上自行签发会话）。

**异步任务结果文件（单实例）**：导入导出任务的中间文件写在**文件存储根之外**的工作目录 `./task-files`（`jffast.system.task.file-dir`，可经 `JFFAST_TASK_FILE_DIR` 覆盖）——存储根不对外静态映射，但把敏感产物与业务上传混放仍会让文件管理页/归属审计暴露它们；保持根外独立目录，读取只经 `/sys/task/download/{id}`（登录 + 归属校验）。配错会启动失败。任务归属按 `create_by` 隔离。默认形态只适用于**单实例**：多实例部署必须把该目录挂成共享卷或改用对象存储，否则在另一实例下载会返回「文件不存在或已清理」。

### 前端功能

- ✅ **登录页** — 暗黑/明亮双主题
- ✅ **仪表盘** — 系统概览面板
- ✅ **系统管理** — 用户/角色/菜单/部门/岗位/字典/日志/文件管理/异步任务
- ✅ **系统监控** — CPU/内存/磁盘/JVM 实时监控
- ✅ **缓存管理** — Redis 信息查看、缓存清理
- ✅ **暗黑模式** — TDesign 主题切换
- ✅ **国际化** — 中英文切换（`shared/src/locales` 词条全量，`common.*` / `pages.<域>.<页面>.*` 命名，随语言即时切换）
- ✅ **全局水印** — 登录后叠加「应用名 + 用户名 + 时间」水印，防截图泄露
- ✅ **移动端适配** — 手机/平板断点自适应（侧边栏抽屉、顶栏压缩、内容横向滚动）
- ✅ **多标签页** — 标签页导航
- ✅ **面包屑** — 路由面包屑

---

## 🧩 模块说明

```
jffast/
├── jffast-bom/                    版本管理（BOM）
├── jffast-common/                 基础层
│   ├── BaseEntity                 实体基类（id/tenantId/createBy/updateBy...）
│   ├── BaseService                服务基类（数据权限/登录用户）
│   ├── BaseController             控制器基类
│   ├── R<T>                       统一响应封装
│   ├── LoginUtil                  登录工具（反射解耦）
│   └── BusinessException          业务异常
├── jffast-starters/               Starter 聚合模块
│   ├── jffast-starter-mybatis/    数据库 Starter
│   │   ├── 分页插件                自动配置（MySQL）
│   │   ├── 乐观锁插件              自动配置
│   │   ├── 自动填充                createBy/updateBy/createTime/updateTime
│   │   ├── 数据权限                jffast.mybatis.data-scope.enabled
│   │   └── 动态数据源              @DS 注解（jffast.datasource.dynamic.enabled，默认关闭）
│   ├── jffast-starter-web/        Web Starter
│   │   ├── 全局异常处理            自动配置
│   │   ├── Jackson 全局配置        日期/空值/时区
│   │   ├── springdoc 接口文档       自动配置
│   │   ├── XSS 过滤               jffast.web.xss.enabled
│   │   └── TraceId 链路           jffast.web.trace-id.enabled
│   ├── jffast-starter-security/   安全 Starter
│   │   ├── Sa-Token 认证          自动配置
│   │   ├── @RateLimit 限流        Resilience4j 令牌桶
│   │   ├── @DistributedLock 分布式锁  Redis SETNX
│   │   └── @Idempotent 防重复提交  保存类接口幂等拦截
│   ├── jffast-starter-redis/      缓存 Starter
│   │   └── RedisUtil             Redis 操作工具
│   ├── jffast-starter-log/        日志 Starter
│   │   └── @SLog                 操作日志注解
│   ├── jffast-starter-file/       文件存储 Starter
│   │   ├── LocalFileStorageService  本地存储
│   │   ├── MinIOFileStorageService  MinIO 存储
│   │   └── AliyunOss / TencentCosFileStorageService  阿里云 OSS / 腾讯云 COS
│   ├── jffast-starter-excel/      Excel Starter
│   │   └── FastExcel             导入导出
│   ├── jffast-starter-job/        定时任务 Starter
│   │   ├── Quartz 调度            自动配置 + JDBC 持久化
│   │   └── @JfFastJob             自定义任务注解
│   ├── jffast-starter-flowable/  工作流 Starter
│   │   ├── Flowable 8 引擎        BPMN 2.0 流程引擎
│   │   ├── FlowService            门面封装 Repository/Runtime/Task/History
│   │   └── AssigneeResolver       审批人解析 SPI 接口
│   ├── jffast-starter-social/     社交账号绑定 Starter
│   │   └── OAuth2                GitHub/Gitee/Microsoft 第三方账号绑定（授权/回调/绑定，不含直接登录）
│   ├── jffast-starter-oauth2-client/  OAuth2 客户端 Starter
│   │   └── 调用第三方                client_credentials/authorization_code + 内置 GitHub/Gitee/Microsoft
│   └── jffast-starter-demo-mode/  演示模式 Starter
│       └── DB 写短路 + 文件/任务副作用拦截（jffast.demo-mode.enabled，默认关闭）
├── jffast-biz/                业务模块聚合模块
│   ├── jffast-system/             系统管理模块
│   │   ├── SysUser/SysRole/SysMenu  用户/角色/菜单
│   │   ├── SysDept/SysDict/SysLog   部门/字典/日志
│   │   ├── SysPost/SysTask          岗位/异步任务（导入导出）
│   │   ├── SysSafe                 安全策略
│   │   ├── SysNotification          通知管理
│   │   ├── SysJob/SysJobLog         定时任务管理
│   │   └── CodeGenController        代码生成器
│   ├── jffast-flow/               工作流业务模块
│   │   ├── WfCategory              流程分类
│   │   ├── WfProcessController     流程定义/部署/实例
│   │   ├── WfTaskController        任务管理（待办/签收/审批/转办）
│   │   ├── WfHistoryController     历史查询（已办/审批记录）
│   │   └── JfFastAssigneeResolver  审批人解析（role/dept → userIds）
│   ├── jffast-demo/               示例业务模块（用户模板）
│   └── jffast-ai/                 AI 知识库模块
│       ├── AiKnowledgeBase         知识库
│       ├── AiDocument              文档
│       ├── AiConversation          对话与消息
│       └── （仅存储管理，不含大模型调用）
├── jffast-boot/                   可运行应用
├── deploy/                        部署与初始化（InitDb.java、compose、Helm、init.sh）
└── sql/                           SQL 脚本
```

---

## 🚀 快速开始

> 第一次上手直接看 **[docs/quickstart.md](docs/quickstart.md)**：本地脚本 / 接入已有中间件 / Docker 三条路径、默认账号、常见问题一页讲清。下面是速查版。

### 环境要求

| 依赖      | 版本     |
| ------- | ------ |
| JDK     | 21+    |
| Maven   | 3.9+   |
| MySQL   | 8.0+   |
| Redis   | 7.0+   |
| Node.js | 22.22.1+（推荐 24 LTS） |

### 1. 本地一键启动

```bash
git clone https://github.com/jfspeed/jffast.git
cd jffast

# 1）起 MySQL + Redis（已自备可跳过；容器默认 root/test1234、库 jffast）
docker compose up -d

# 2）初始化数据库（JDK 21 直接运行单文件源码，免编译）
java deploy/InitDb.java

# 3）编译并启动后端（默认 profile=dev）
mvn clean install -DskipTests
cd jffast-boot && mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

前端另 clone `jffast-ui` 到同级目录后 `npm ci && npm run dev`（见 [jffast-ui](https://github.com/jfspeed/jffast-ui)）。

> **已有共用的 MySQL / Redis（不跑 Docker）**：跳过 `docker compose up -d`，先在当前终端导出 `MYSQL_HOST / MYSQL_PORT / MYSQL_DB / MYSQL_USER / MYSQL_PASSWORD` 与 `REDIS_HOST / REDIS_PORT / REDIS_DATABASE / REDIS_PASSWORD`（`MYSQL_DB` 选本项目独立库名，`REDIS_DATABASE` 选未被其他应用占用的序号），再执行同样的 `java deploy/InitDb.java` 和后端启动命令即可。完整步骤与 PowerShell 写法见 [docs/quickstart.md](docs/quickstart.md)「已有共用的 MySQL / Redis」。

> **Windows 用户**：上面这套本地启动命令在 PowerShell / CMD 下可直接照抄（无需改动）；`bash deploy/init.sh` 等 `.sh` 脚本需要 Git Bash 或 WSL。PowerShell 里没有 `export`，环境变量写法见「方式 B → 3）启动」的 PowerShell 示例。

**`deploy/InitDb.java` 的前提与行为**：

- 前提：JDK 21；能访问 Maven 仓库（首次自动下载 `mysql-connector-j` 到 `~/.jffast/lib/`）或本机已有驱动（`-cp` / `--driver-jar` / `JFFAST_MYSQL_JDBC_JAR` / `deploy/lib/` / `~/.m2`）。
- 默认连接 `127.0.0.1:3306`（`root` / `test1234`，库 `jffast`，不存在则自动建 utf8mb4 库）；可用 `--host/--port/--user/--password/--db` 或环境变量 `MYSQL_*` 覆盖；`--with-demo` / `--with-ai` 追加可选模块脚本。
- 库中已有表时拒绝执行（Flowable 建表脚本非幂等）；需要重来时先手动 `DROP DATABASE` 或换 `--db`。
- 不想用脚本或拿不到驱动：改用 Docker 全栈，或用 `mysql --default-character-set=utf8mb4` 按下方清单逐个导入（详见 [docs/quickstart.md](docs/quickstart.md)）。

### 2. 初始化数据库（手工导入清单）

不用脚本时，下面 5 条 `SOURCE` 行按行序导入：前 3 条必选，后 2 条（`--` 注释）是可选模块，不需要可保持注释。

```sql
-- 固定会话字符集（避免中文种子双重编码）
SET NAMES utf8mb4;

-- 创建数据库
CREATE DATABASE jffast DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- 系统表结构：系统表 + Quartz + 岗位 / 异步任务 / 文件 / 通知模板 / 社交绑定 / 工作流业务表
SOURCE sql/system_sql.sql;

-- Flowable 工作流引擎表（必须在首次启动前导入；逐条 create table，非幂等，引擎已建过表的库不要再导）
SOURCE sql/flowable_schema/flowable_mysql_all.sql;

-- 初始数据：默认账号 admin、菜单、角色、字典、通知模板、流程分类等
SOURCE sql/system_init_data.sql;

-- 示例模块：表 + 菜单 + 示例定时任务（可选，默认不执行；需要示例模块时去掉注释）
-- SOURCE sql/demo_all.sql;

-- AI 知识库模块：表 + 「AI 中心」菜单（可选，默认不执行；需要时去掉注释）
-- SOURCE sql/ai_knowledge.sql;
```

> **字符集**：`mysql` 客户端默认按 latin1 解释输入。导入任何带中文的种子前，先在同一会话执行 `SET NAMES utf8mb4;`（或启动客户端时加 `--default-character-set=utf8mb4`），否则中文菜单名会被双重编码成 `å·¥ä½œæµ…` 这类乱码。`deploy/InitDb.java` 与 Docker 首启播种（`deploy/seed-sql.sh`）均已固定 utf8mb4。
>
> **Flowable 表不能省、且要在首次启动前导入**：工作流引擎启动即初始化，而它判断「schema 已存在」时**忽略当前库**——同一 MySQL 实例里任意库有 `ACT_GE_PROPERTY` 就走 `upgrade` 分支，本库缺表即以 `Table 'xxx.act_ge_property' doesn't exist` 启动失败，与是否真用到工作流无关。

### 3. 编译运行

```bash
mvn clean install -DskipTests
cd jffast-boot
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

> **profile**：`spring.profiles.default=dev`，不显式指定时自动激活 dev（数据源、Redis 等连接配置全部位于 `application-dev.yml`）；显式写法更稳妥：`mvn spring-boot:run -Dspring-boot.run.profiles=dev`，或 `java -jar target/jffast-boot.jar --spring.profiles.active=dev`。
>
> **dev 是开发态，不是部署态**：dev 下 admin 初始口令是随仓库公开的测试值、Swagger 默认开放、数据源与 Redis 走本机默认值。**生产部署必须显式设置 `SPRING_PROFILES_ACTIVE=prod`**：`application-prod.yml` 中 `RSA_PRIVATE_KEY` / `JFFAST_INIT_PASSWORD` / `MYSQL_PASSWORD` / `REDIS_PASSWORD` 均为必填（缺失即启动失败）。以 dev 启动时，启动日志会打印一段告警横幅逐条列出上述暴露项（`DevProfileGuard`）。
>
> **Docker 场景同理**：`Dockerfile` 的 ENTRYPOINT 会校验 `SPRING_PROFILES_ACTIVE`，未传即立即退出（fail-fast）：`docker run -e SPRING_PROFILES_ACTIVE=prod ...`。详见 [部署指南](deploy/README.md)。

### 4. 访问

- 接口文档：<http://localhost:7200/jffast-api/swagger-ui.html>
- 前端页面：<http://localhost:7201>（jffast-ui dev server，代理后端 `/jffast-api`）
- 默认账号：`admin` / `test1234`（公开测试值，**登录后请立即修改**）

> **安全提示**：`test1234` 是随仓库公开的测试口令，**仅用于本地体验**。生产环境：prod profile 下 `JFFAST_INIT_PASSWORD` **必填**（缺失启动失败），且请登录后立即改密；同时务必更换 RSA 密钥对（见 [部署指南](deploy/README.md)）。如不想使用固定口令，可将 `jffast.system.init-password` 置空，系统会随机生成强口令并打印到启动日志。
>
> **演示站**：`--spring.profiles.active=demo` 启动即可对外展示——增删改可操作、返回成功但不入库（详见 [`docs/demo-mode.md`](docs/demo-mode.md)）。前端构建时注入 `VITE_DEMO_MODE=true` 显示演示横幅。
>
> **接口文档安全提示**：开发环境（dev）`jffast.swagger.enabled: true` 默认开放；生产环境（prod）`jffast.swagger.enabled: false` 默认关闭，如需开启请在 `application-prod.yml` 中配置并配合网关/反向代理的访问控制。

---

## 🚀 部署

| 方式 | 适用场景 | MySQL / Redis | 你要做的 |
| ---- | -------- | ------------- | -------- |
| **A 容器化（一条命令）** | 新机器、快速体验、演示 | compose 自带（容器） | 并列 clone 两仓 → `bash deploy/init.sh` → `docker compose up -d --build` |
| **B 只打 jar 包** | 已有 MySQL / Redis，只想自己起进程 | 自备 | `mvn package` → 初始化库 → `java -jar` |

> 单容器、Docker Compose、Kubernetes + Helm、K8s 原生 Manifests、「只取镜像自己写编排」与排错见 [部署指南](deploy/README.md)。
>
> **硬约束**：后端 `RSA_PRIVATE_KEY` 与前端 `VITE_RSA_PUBLIC_KEY` 必须是**同一对**。不成对时服务能正常起来，只有登录必失败，且不会有任何明显报错。

### 方式 A：容器化部署（推荐）

前置：Docker 24+ / Docker Compose v2。

**1）两仓 clone 到并列目录**（`init.sh` 靠这个并列关系自动同步公钥）：

```
<你的工作目录>/
├── jffast/       ← 本仓（后端）
└── jffast-ui/    ← 前端仓
```

```bash
git clone https://github.com/jfspeed/jffast.git
git clone https://github.com/jfspeed/jffast-ui.git
docker network create jffast-net        # 两栈共用的外部网络，只需建一次
```

**2）一条命令准备 `.env`**

```bash
cd jffast
bash deploy/init.sh
```

它做四件事：

1. 从 `deploy/.env.example` 生成 `deploy/.env`（已存在则只补缺；`--force` 重建并备份旧文件）；
2. 生成 RSA 密钥对，并把**公钥自动写进并列的 `../jffast-ui/deploy/.env`**（两仓不在同机时打印出来手动抄）；
3. 随机生成 `JFFAST_INIT_PASSWORD` / `MYSQL_PASSWORD` / `REDIS_PASSWORD`（样例里的 `test1234` 会被换掉；想自己定就先 `export` 再跑脚本）；
4. 跑 `docker compose config` 自检（编排不接受就报错退出），最后打印访问地址、账号、数据卷落点和启动命令。

**3）起后端栈**（首次会在服务器上编译镜像；MySQL 首启由 `deploy/seed-sql.sh` 自动以 utf8mb4 播种默认 3 个脚本，无需手工导 SQL）

```bash
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build
```

**4）起前端栈**

```bash
cd ../jffast-ui
bash deploy/init.sh          # 公钥自动从后端仓读取；读不到就报错退出，不会凭空造一个
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build
```

**5）访问**：<http://localhost:7201/> —— 账号 `admin`，口令见后端 `deploy/.env` 的 `JFFAST_INIT_PASSWORD`（登录后请立即改密）。

默认端口与落点：

| 项 | 默认 | 说明 |
| -- | ---- | ---- |
| 前端 | `7201` | `WEB_HOST_PORT`（前端仓 `.env`），挂根路径 `/` |
| 后端 | `7200` | `BACKEND_HOST_PORT`；容器内 context-path `/jffast-api` |
| MySQL | `3306` | `MYSQL_HOST_PORT`，仅绑回环 |
| Redis | `6379` | `REDIS_HOST_PORT`，仅绑回环 |
| 数据卷 | `jffast-backend_mysql-data` / `_redis-data` | 前缀来自 compose 顶部的 `name:` |

常用命令：

```bash
docker compose -f deploy/docker-compose.yml --env-file deploy/.env logs -f backend   # 看后端日志
docker compose -f deploy/docker-compose.yml --env-file deploy/.env down               # 停止（数据卷保留）
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build      # 更新代码后重建
```

> `deploy/.env` 含私钥与口令，**不要提交进仓库**（`.gitignore` 已忽略）。

### 方式 B：只打 jar 包，接入你自己的 MySQL / Redis

**1）打包**

```bash
mvn clean package -DskipTests
# 产物：jffast-boot/target/jffast-boot.jar（fat jar，含全部依赖）
```

**2）准备数据库**（MySQL 8.0+，utf8mb4）

```bash
# 一条命令：建库 + 按固定顺序导入（前提见「快速开始」的 InitDb.java 说明）
java deploy/InitDb.java --host <你的MySQL> --port 3306 --user <用户> --password '<口令>' --db jffast

# 或按「快速开始 → 2. 初始化数据库」的 5 条清单用 mysql 客户端手工导入：
#   mysql --default-character-set=utf8mb4 -uroot -p jffast < sql/<清单里的文件>.sql
```

**3）启动**

```bash
export SPRING_PROFILES_ACTIVE=prod
export SERVER_PORT=7200
export MYSQL_HOST=<你的MySQL> MYSQL_PORT=3306 MYSQL_DB=jffast
export MYSQL_USER=<用户> MYSQL_PASSWORD=<口令>
export REDIS_HOST=<你的Redis> REDIS_PORT=6379 REDIS_PASSWORD=<口令> REDIS_DATABASE=0
export RSA_PRIVATE_KEY='<私钥>' RSA_PUBLIC_KEY='<公钥>'   # 必须与前端 VITE_RSA_PUBLIC_KEY 同一对
export JFFAST_INIT_PASSWORD='<admin 初始口令>'             # prod 必填
export JFFAST_FILE_SIGN_SECRET='<文件签名密钥>'            # prod 必填，多实例须一致

java -jar jffast-boot/target/jffast-boot.jar
```

Windows PowerShell 等价写法（`export` 改为 `$env:`）：

```powershell
$env:SPRING_PROFILES_ACTIVE = 'prod'
$env:SERVER_PORT = '7200'
$env:MYSQL_HOST = '<你的MySQL>'; $env:MYSQL_PORT = '3306'; $env:MYSQL_DB = 'jffast'
$env:MYSQL_USER = '<用户>'; $env:MYSQL_PASSWORD = '<口令>'
$env:REDIS_HOST = '<你的Redis>'; $env:REDIS_PORT = '6379'; $env:REDIS_PASSWORD = '<口令>'; $env:REDIS_DATABASE = '0'
$env:RSA_PRIVATE_KEY = '<私钥>'; $env:RSA_PUBLIC_KEY = '<公钥>'   # 必须与前端 VITE_RSA_PUBLIC_KEY 同一对
$env:JFFAST_INIT_PASSWORD = '<admin 初始口令>'                   # prod 必填
$env:JFFAST_FILE_SIGN_SECRET = '<文件签名密钥>'                  # prod 必填，多实例须一致

java -jar jffast-boot/target/jffast-boot.jar
```

- 健康检查：`curl http://localhost:7200/jffast-api/actuator/health`
- 初始口令三态：`JFFAST_INIT_PASSWORD` 有值用该值；留空则随机生成并打印到启动日志（只显示一次）；未注入时使用公开测试值 `test1234` 并打 WARN（仅本地体验）。
- 本地文件存储落在工作目录 `./upload`（`client_max_body_size` 后端上限 20MB）。`/upload/**` 无静态映射，nginx **不需要**放行该前缀；文件读取统一走 `/sys/file/download/{id}`（受控下载）与 `/sys/file/view/**`（签名直显，匿名白名单）。
- 异步导入导出的临时 xlsx 落在工作目录 `./task-files`（可用 `JFFAST_TASK_FILE_DIR` 改），**不要**指到 `./upload` 里面：存储根内的文件会进入 `sys_file` 归属审计与文件管理页视野，敏感产物保持根外独立目录；指错会直接启动失败。该目录不需要 nginx 放行，只经 `/sys/task/download/{id}`（登录 + 归属校验）读取。

**4）前端**只打 `dist/` 再用自己的 nginx 托管，见 [jffast-ui](https://github.com/jfspeed/jffast-ui) README 的「部署 → 方式 B」。

---

## ⚙️ 配置指南

### 环境变量

配置通过环境变量注入，完整定义见 `jffast-boot/src/main/resources/application-{dev,prod}.yml`：

| 环境变量              | 说明            | 默认值       |
| ----------------- | ------------- | --------- |
| `MYSQL_HOST`      | MySQL 主机      | 127.0.0.1 |
| `MYSQL_PORT`      | MySQL 端口      | 3306      |
| `MYSQL_DB`        | 数据库名          | jffast    |
| `MYSQL_USER`      | 数据库用户名        | root      |
| `MYSQL_PASSWORD`  | 数据库密码         | test1234  |
| `REDIS_HOST`      | Redis 主机      | 127.0.0.1 |
| `REDIS_PORT`      | Redis 端口      | 6379      |
| `REDIS_PASSWORD`  | Redis 密码      | test1234  |
| `RSA_PRIVATE_KEY` | RSA 私钥（密码解密用） | dev 自动生成；prod 必填 |
| `RSA_PUBLIC_KEY`  | RSA 公钥（前端加密用） | dev 自动生成；prod 必填 |
| `JFFAST_FILE_SIGN_SECRET` | 文件签名 HMAC 密钥 | dev/test 自动生成；prod 必填 |
| `JFFAST_INIT_PASSWORD` | admin 初始口令 | dev 为 `test1234`；prod 必填 |

> **关于 RSA 密钥对（登录密码加密传输）**：
>
> - 仓库**不存放任何密钥字面量**：dev / test 未配置时由 `RsaKeyInitializer` 在启动时自动生成一次性密钥对（打印 WARN，密钥只存在于进程内存）
> - 前端公钥通过 `GET /sys/rsaPublicKey` 动态下发，无需手工同步
> - ⚠️ **生产环境必须显式注入**：多实例部署时各实例密钥必须一致，否则登录请求打到不同实例会解密失败
> - 生成方式：运行 `cn.jfspeed.common.security.util.RsaKeyGenerator` 的 main 方法（或 `bash deploy/gen-rsa.sh`）
> - 私钥注入后端 `RSA_PRIVATE_KEY`，公钥同步到前端：开发写 `.env.development`，生产构建用 `VITE_RSA_PUBLIC_KEY=<公钥> npm run build` 或 `.env.release.local`（前端 `npm run build` 走 `--mode release`）

### Starter 配置一览

```yaml
jffast:
  mybatis:
    tenant:
      enabled: true               # 启用内置多租户行隔离（默认开启；可按需关闭退回单租户）
      column: tenant_id           # 租户字段名
      ignore-tables:              # 忽略租户字段的表（完整清单见 application.yml）
        - sys_menu
        - sys_safe
        - sys_role_menu
        - sys_tenant
        - sys_oauth2_client_config
        - sys_notification_template_group
      ignore-urls: []             # 跳过租户上下文解析的请求路径（Ant 风格）
    data-scope:
      enabled: true              # 启用数据权限（默认装配）
  web:
    trace-id:
      enabled: true               # 启用 TraceId 链路追踪
    xss:
      enabled: true               # 启用 XSS 过滤
  file:
    storage:
      type: local                 # 存储类型：local / minio / aliyun-oss / tencent-cos
      local:
        path: upload              # 本地存储路径（读取统一走 /sys/file 受控接口）
        access-path: /upload      # 本地存储 URL 前缀（存储层拼装/反解用；/upload/** 不对外提供静态访问）
      minio:
        endpoint: http://localhost:9000
        access-key: minioadmin
        secret-key: minioadmin
        bucket-name: jffast
    record:
      required: true              # 上传必须登记 sys_file（false = 显式降级，仅在无 DB 的极端场景）
    sign:
      secret: ''                  # HMAC 签名密钥；生产（非 dev/test profile）必须显式配置，否则启动失败
  flow:
    enabled: true                 # 启用 Flowable 工作流引擎
  job:
    enabled: true                 # 启用定时任务

spring:
  quartz:
    job-store-type: jdbc          # 使用数据库存储
    jdbc:
      initialize-schema: never    # 不自动建表（QRTZ_* 已含在 sql/system_sql.sql）
    properties:
      org.quartz.scheduler.instanceName: JfFastScheduler
      org.quartz.scheduler.instanceId: AUTO
      org.quartz.threadPool.threadCount: "10"
      org.quartz.jobStore.driverDelegateClass: org.quartz.impl.jdbcjobstore.StdJDBCDelegate
      org.quartz.jobStore.tablePrefix: QRTZ_
      org.quartz.jobStore.isClustered: "true"
      org.quartz.jobStore.clusterCheckinInterval: "20000"
      org.quartz.jobStore.misfireThreshold: "60000"
    auto-startup: true
    overwrite-existing-jobs: true
```

**多租户使用约定**：

- 初始化 SQL 会创建默认租户（`tenant_code = default`），超级管理员可在「系统管理 → 租户管理」维护租户；默认租户不可改删。
- 普通用户只能看到自己归属租户的数据；平台超级管理员可通过请求头 `X-Tenant-Id` 切换视角，未带请求头时按全量平台视角运行。
- 定时任务、消息消费者、`@Async` 等脱离请求线程的入口不会自动继承租户上下文，需在提交侧捕获租户、执行侧用 `TenantScopeBridge` 挂载并在 `finally` 清理。
- 租户禁用或到期后，登录与创建用户会被拒绝；删除租户前需自行清理该租户的业务数据（当前仅物理删除 `sys_tenant` 记录，不做业务表级联清理）。

### 社交账号绑定（可选）

社交账号绑定 Starter 默认关闭。开启前需要先在第三方平台（GitHub / Gitee …）登记回调地址：

```yaml
jffast:
  social:
    enabled: true
    # 为空时由各平台的 client-secret 派生；多实例部署请显式配成同一个值
    state-secret: ${JFFAST_SOCIAL_STATE_SECRET:}
    providers:
      github:
        client-id: ${GITHUB_CLIENT_ID:}
        client-secret: ${GITHUB_CLIENT_SECRET:}
        redirect-uri: ${GITHUB_REDIRECT_URI:http://localhost:7201/social/callback}
      gitee:
        client-id: ${GITEE_CLIENT_ID:}
        client-secret: ${GITEE_CLIENT_SECRET:}
        redirect-uri: ${GITEE_REDIRECT_URI:http://localhost:7201/social/callback}
```

**`redirect-uri` 填前端地址，不是后端接口地址。** 授权码只能用一次、且必须由后端兑换成
access_token，所以完整链路是：

1. 前端调 `GET /social/authorize?provider=github` 拿到授权链接，弹窗打开；
2. 用户在第三方平台授权，平台按 `redirect-uri` 回跳到前端中转页 `/social/callback`；
3. 中转页把 `code` / `state` 用 `postMessage` 交回发起绑定的那个同源窗口；
4. 该窗口调 `GET /social/callback?code=&state=` 由后端兑换，拿到一次性绑定票据；
5. 再调 `POST /social/bind` 提交票据，绑定到当前登录用户。

第 3 步的 `targetOrigin` 取中转页自身的 origin，所以只有与本应用同源的窗口能拿到授权码，
第三方页面即使把中转页开成自己的子窗口也取不到。平台标识（provider）由服务端从**签名 state**
里解码得到，回跳地址不需要（也不应该）带 provider 参数。

> 前端是 history 路由，部署时需要把 `/social/callback` 回退到 `index.html`
> （前端仓 nginx 模板已包含该规则）。

### CRUD 开发约定

| 操作     | 路径             | HTTP 方法 | 说明                  |
| ------ | -------------- | ------- | ------------------- |
| 分页查询   | `/page`        | GET     | 参数：pageNo, pageSize |
| 详情     | `/detail/{id}` | GET     | -                   |
| 新增     | `/create`      | POST    | @RateLimit          |
| 修改     | `/update`      | PUT     | @DistributedLock    |
| 删除     | `/{id}`        | DELETE  | -                   |
| 列表(全部) | `/all`         | GET     | -                   |

### 多数据库支持

jffast 基于 MyBatis-Plus，**代码层原生支持多数据库**，`PaginationInnerInterceptor` 自动识别 DbType，无需手动配置。`jffast-starter-mybatis` 的所有 JDBC 驱动依赖均为 `optional=true`，由应用启动模块（`jffast-boot`）显式声明目标数据库驱动。

支持矩阵：MySQL / PostgreSQL / Oracle / 达梦 DM / 人大金仓 Kingbase。切换数据库只需两步：

1. 在 `jffast-boot/pom.xml` 替换驱动依赖（MySQL → PG/Oracle/DM/Kingbase）
2. 在 `application-dev.yml` 修改 `driver-class-name` 与 `url`

连接 URL 与驱动坐标速查：

| 数据库 | `driver-class-name` | `url` 示例 |
|--------|---------------------|-------------|
| MySQL | `com.mysql.cj.jdbc.Driver` | `jdbc:mysql://127.0.0.1:3306/jffast?useUnicode=true&characterEncoding=utf-8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true`（与 `application-dev.yml` 默认值一致） |
| PostgreSQL | `org.postgresql.Driver` | `jdbc:postgresql://127.0.0.1:5432/jffast` |
| Oracle | `oracle.jdbc.OracleDriver` | `jdbc:oracle:thin:@127.0.0.1:1521/ORCL` |
| 达梦 DM | `dm.jdbc.driver.DmDriver` | `jdbc:dm://127.0.0.1:5236` |
| 人大金仓 Kingbase | `com.kingbase8.Driver` | `jdbc:kingbase8://127.0.0.1:54321/jffast` |

> 注意：`sql/` 目录下的建表与初始化脚本**只有 MySQL 方言**，切换数据库需自行按目标方言调整 DDL（自增列、引号、时间函数等差异较大）；驱动坐标见 `jffast-starters/jffast-starter-mybatis/pom.xml`。

### 分页响应格式

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "total": 100,
    "pages": 10,
    "list": [...]
  }
}
```

---

## 📖 开发示例

### 后端 — 5 分钟创建一个模块

参考 `jffast-biz/jffast-demo` 模板，创建自己的业务模块：

**1. 创建模块目录**

```
jffast-biz/jffast-order/
├── pom.xml
└── src/main/java/cn/jfspeed/order/
    ├── controller/OrderController.java
    ├── service/OrderService.java
    ├── mapper/OrderMapper.java
    ├── entity/Order.java
    └── domain/dto/OrderRequest.java
```

**2. 创建实体**

```java
@Data
@TableName("biz_order")
@Schema(title = "订单")
public class Order extends BaseEntity {
    @Schema(title = "订单号")
    private String orderNo;
    @Schema(title = "金额")
    private BigDecimal amount;
}
```

**3. 创建 Mapper**

```java
@Mapper
public interface OrderMapper extends BaseMapper<Order> {}
```

**4. 创建 Service**

```java
@Service
public class OrderService extends BaseService<OrderMapper, Order> {}
```

**5. 创建请求 DTO**（写操作入参不直接用 Entity，见 `docs/开发规范.md` §10）

```java
@Data
@Schema(title = "订单保存请求")
public class OrderRequest {
    @Schema(title = "ID（修改时必填）")
    private Long id;

    @NotBlank(message = "订单号不能为空")
    @Schema(title = "订单号")
    private String orderNo;

    @Schema(title = "金额")
    private BigDecimal amount;
}
```

**6. 创建 Controller**

```java
@RestController
@RequestMapping("/biz/order")
@Tag(name = "订单管理")
public class OrderController extends BaseController<OrderService, Order> {

    @GetMapping("/page")
    @Operation(summary = "分页查询")
    public R page(@ParameterObject PageReq pageReq) {
        return R.success(service.page(pageReq));
    }

    @PostMapping("/create")
    @Operation(summary = "新增")
    @SLog(title = "订单")
    @RateLimit(value = "default")
    public R create(@RequestBody @Valid OrderRequest req) {
        return R.status(service.save(BeanUtil.copyProperties(req, Order.class)));
    }
}
```

**7. 添加依赖**

在 `jffast-boot/pom.xml` 中添加：

```xml
<dependency>
    <groupId>cn.jfspeed</groupId>
    <artifactId>jffast-module-order</artifactId>
</dependency>
```

在 `jffast-bom/pom.xml` 中添加版本管理：

```xml
<dependency>
    <groupId>cn.jfspeed</groupId>
    <artifactId>jffast-module-order</artifactId>
    <version>${project.version}</version>
</dependency>
```

### 前端 — 3 个文件搞定一个模块

**1. API（1 行代码）**

```javascript
// api/modules/order.js
import { createCrud } from '@/api/core/crud';
export const orderApi = createCrud('/biz/order');
```

**2. 列表页**

```vue
<script setup>
import { onMounted } from 'vue';
import { useTable } from '@/hooks/useTable';
import { orderApi } from '@/api/modules/order';
import Save from './save.vue';

// useTable 接收 CRUD API 对象，统一托管分页/搜索/选择/弹窗
const {
  loading,
  pageParams,
  dialog,
  saveRef,
  handleSearch,
  resetSearch,
  handleDelete,
  handleBatchDelete,
  handleSaveSuccess,
  add,
  edit,
  show,
  handlePageChange,
  handleSizeChange,
  fetchData,
} = useTable(orderApi, { defaultSearch: { orderNo: '' } });

onMounted(() => fetchData());
</script>

<template>
  <t-card>
    <t-table :data="pageParams.list" :loading="loading" row-key="id" />
    <t-pagination
      :current="pageParams.pageNum"
      :page-size="pageParams.pageSize"
      :total="pageParams.total"
      @current-change="handlePageChange"
      @page-size-change="handleSizeChange"
    />
    <save v-if="dialog.save" ref="saveRef" @success="handleSaveSuccess" @closed="dialog.save = false" />
  </t-card>
</template>
```

**3. 表单弹窗**

```vue
<script setup>
import { useForm } from '@/hooks/useForm';
import { orderApi } from '@/api/modules/order';

const emit = defineEmits(['success', 'closed']);

// useForm 接收 options（defaultForm / rules），提交时再把 API 传给 submit
const { visible, mode, isSaving, formRef, form, rules, titleMap, open, setData, submit } = useForm({
  defaultForm: { id: '', orderNo: '' },
});

const onSubmit = async () => {
  const res = await submit(orderApi);
  if (res?.code === 200) {
    visible.value = false;
    emit('success');
  }
};

// 供列表页通过 ref 调用：open('add' | 'edit' | 'show')、setData(row)
defineExpose({ open, setData });
</script>

<template>
  <t-dialog v-model:visible="visible" :header="titleMap[mode]" @closed="emit('closed')">
    <t-form ref="formRef" :data="form" :rules="rules" :disabled="mode === 'show'">
      <t-form-item label="订单号" name="orderNo">
        <t-input v-model="form.orderNo" />
      </t-form-item>
    </t-form>
    <template #footer>
      <t-button v-if="mode !== 'show'" theme="primary" :loading="isSaving" @click="onSubmit">保存</t-button>
    </template>
  </t-dialog>
</template>
```

---

## 📚 文档索引

| 文档 | 内容 |
| ---- | ---- |
| [docs/quickstart.md](docs/quickstart.md) | 新用户上手：本地脚本 / Docker 两种启动方式、默认账号、常见问题 |
| [deploy/README.md](deploy/README.md) | 部署指南：单容器 / Compose / Helm / K8s 原生 / 独立部署 / 排错 |
| [docs/开发规范.md](docs/开发规范.md) | 后端开发规范（编码、分层、注解、数据库、测试、代码生成器等） |
| [docs/flowable.md](docs/flowable.md) | 工作流（Flowable 8）：能力、配置、表、接口、前端页面 |
| [docs/api-rate-limiting.md](docs/api-rate-limiting.md) | 接口限流 `@RateLimit` 配置与语义 |
| [docs/demo-mode.md](docs/demo-mode.md) | 演示模式（写操作短路、不落库） |
| [SECURITY.md](SECURITY.md) | 安全策略、安全基线与已知取舍 |

---

## 📜 许可证

本项目基于 [Apache License 2.0](LICENSE) 开源。

---

## 🏛️ 相关项目

| 项目                             | 说明              | 许可证        |
| ------------------------------ | --------------- | ---------- |
| [jffast-ui](https://github.com/jfspeed/jffast-ui) | Base 前端 | Apache 2.0 |

开发约定、命名规范与完整示例详见 [后端开发规范](docs/开发规范.md)；前端交互（Monorepo、CRUD 工厂、组件/Hooks、权限指令、i18n）详见前端仓 [jffast-ui 前端开发指南](https://github.com/jfspeed/jffast-ui/blob/main/docs/%E5%89%8D%E7%AB%AF%E5%BC%80%E5%8F%91%E6%8C%87%E5%8D%97.md)。