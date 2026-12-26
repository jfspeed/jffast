# 快速上手（Quickstart）

第一次接触 jffast 的开发者：按本文在本地把后端（和可选的前端）跑起来，全程约 5 分钟。

| 方式 | 适合 | 需要 | 入口命令 |
| ---- | ---- | ---- | -------- |
| **A 本地脚本**（推荐） | 日常开发、调试 | JDK 21、Maven 3.9+、Docker（或自备 MySQL 8 / Redis 7） | `java deploy/InitDb.java` |
| **A2 接入已有中间件** | 团队/本机已有共用的 MySQL、Redis，不想再起容器 | JDK 21、Maven 3.9+、已有 MySQL 8 / Redis 7 | 配置 `MYSQL_*` / `REDIS_*` 环境变量后 `java deploy/InitDb.java` |
| **B Docker 全栈** | 只想看效果、演示机 | Docker 24+、Compose v2 | `bash deploy/init.sh` + `docker compose ... up -d --build` |

> **Windows 用户**：方式 A 的命令（`docker compose up -d` / `java deploy/InitDb.java` / `mvn`）在 PowerShell / CMD 下可直接使用，无需改动；方式 B 的 `deploy/init.sh`、`gen-rsa.sh`、`seed-sql.sh` 是 Bash 脚本，需要 Git Bash 或 WSL（不想装 Bash 就走方式 A 手工步骤）。

---

## 方式 A：本地启动（推荐）

### 0. 前提

- **JDK 21**（`java -version` 显示 21 及以上）、**Maven 3.9+**
- **Docker**（用于起 MySQL 8.0 + Redis 7；已自备或接入已有共用中间件见下方「已有共用的 MySQL / Redis」，可跳过）
- **Node.js 22.22.1+（推荐 24 LTS）**——只跑后端可不装
- **初始化脚本的驱动前提**：`deploy/InitDb.java` 是 JDK 21 单文件源码（免编译，`java deploy/InitDb.java` 直接运行），需要一个 MySQL JDBC 驱动 `mysql-connector-j`。脚本按以下顺序自动解析：
  1. `-cp` 已带驱动（`java -cp mysql-connector-j-*.jar deploy/InitDb.java`）
  2. `--driver-jar <jar>` 或环境变量 `JFFAST_MYSQL_JDBC_JAR`
  3. 仓库 `deploy/lib/`
  4. `~/.jffast/lib/`
  5. `~/.m2/repository/com/mysql/mysql-connector-j/`
  6. 从 Maven 仓库下载（官方 Central → 阿里云镜像，可用 `JFFAST_MAVEN_REPO` 指定私服优先）到 `~/.jffast/lib/`
  7. 仓库自带 `mvnw` / `mvnw.cmd` 拉取

  所以**要么能访问 Maven 仓库，要么本机已有驱动 jar**。都没有时脚本会给出明确提示，并告诉你改走「方式 B Docker」或「mysql 客户端手工导入」。

### 1. 获取代码并启动 MySQL + Redis

```bash
git clone https://github.com/jfspeed/jffast.git
cd jffast
docker compose up -d          # MySQL 8.0 + Redis 7；端口 3306 / 6379，只绑 127.0.0.1
docker compose ps             # 等两个服务都 healthy
```

默认账号与库名（与 dev profile 一致）：`root` / `test1234`，库 `jffast`。已自备 MySQL / Redis 则跳过本节，按下方「已有共用的 MySQL / Redis」配置后直接做第 2 步。

#### 已有共用的 MySQL / Redis（方式 A2，不启动 Docker）

中间件已由其他项目或团队搭好（多个项目共用同一套 MySQL / Redis）时，不需要执行 `docker compose up`。为本项目准备**独立的库名**和一个**未被其他应用占用的 Redis database 序号**，在同一个终端导出环境变量；第 2 步的 `InitDb.java` 和第 3 步的后端都读这组变量：

```bash
# macOS / Linux / Git Bash / WSL
export MYSQL_HOST=127.0.0.1  MYSQL_PORT=3306  MYSQL_DB=jffast_dev  MYSQL_USER=root  MYSQL_PASSWORD='<MySQL 口令>'
export REDIS_HOST=127.0.0.1  REDIS_PORT=6379  REDIS_DATABASE=5    REDIS_PASSWORD='<Redis 口令>'
java deploy/InitDb.java
```

```powershell
# Windows PowerShell
$env:MYSQL_HOST='127.0.0.1'; $env:MYSQL_PORT='3306'; $env:MYSQL_DB='jffast_dev'; $env:MYSQL_USER='root'; $env:MYSQL_PASSWORD='<MySQL 口令>'
$env:REDIS_HOST='127.0.0.1'; $env:REDIS_PORT='6379'; $env:REDIS_DATABASE='5'; $env:REDIS_PASSWORD='<Redis 口令>'
java deploy/InitDb.java
```

- **库要独立**：`MYSQL_DB` 不要和其他项目共用（例如不要和另一个项目的 `jffast` 库混用），表结构与种子数据互不隔离。库不存在时 `InitDb.java` 会自动创建（utf8mb4 / utf8mb4_general_ci）；表也必须由本脚本/手工清单导入，尤其 Flowable 表要在首次启动前导入（见常见问题 3）。
- **Redis 要分库**：`REDIS_DATABASE` 默认 `0`。共用同一个 Redis 实例时务必换一个没被别的应用占用的序号（先问中间件管理员）；Sa-Token 登录会话和缓存键都落在这个 database，两个项目共用同库会互相覆盖会话（表现为刚登录就掉线）。如果已有 Redis **没有设口令**：dev profile 的默认口令是 `test1234`（对应 docker compose 起的 Redis），PowerShell 里把 `$env:REDIS_PASSWORD` 设为空字符串等于删除该变量，仍会回落到 `test1234`；请改用启动参数显式置空：`mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dspring-boot.run.arguments=--spring.data.redis.password=`（或把 `application-dev.yml` 里该行默认值改为空；MySQL 无口令同理加 `--spring.datasource.password=`）。
- 不想用环境变量也可以直接给 `InitDb.java` 传 `--host/--port/--user/--password/--db`；但第 3 步启动后端仍要用上面的 `MYSQL_*` / `REDIS_*` 环境变量（或等价的启动参数 / `application-dev.yml` 配置），两边连的必须是同一个库和同一个 Redis database。
- 仅本机开发（dev profile）时 RSA 密钥对启动自动生成，无需配置；生产或多实例部署（prod profile 需 `RSA_PRIVATE_KEY` / `JFFAST_INIT_PASSWORD` 等必填项）见 [部署指南](../deploy/README.md) 与 README「方式 B：只打 jar 包，接入你自己的 MySQL / Redis」。
- 后端不在本机（或不是 `7200` 端口）时，前端在 `jffast-ui` 建 `.env.development.local` 设 `VITE_PROXY_TARGET=http://<后端主机>:7200`，详见 jffast-ui 快速开始。

### 2. 初始化数据库（一条命令）

```bash
java deploy/InitDb.java
```

脚本做的事：

- 目标库不存在时自动创建（`utf8mb4 / utf8mb4_general_ci`）；导入全程强制 utf8mb4，中文菜单不会乱码。
- 固定顺序导入 3 个必选脚本：`system_sql.sql` → `flowable_schema/flowable_mysql_all.sql` → `system_init_data.sql`；加 `--with-demo` 追加 `demo_all.sql`，加 `--with-ai` 追加 `ai_knowledge.sql`。
- **库中已有表时拒绝执行**（Flowable 建表脚本与部分种子非幂等）。需要重来时先 `DROP DATABASE jffast`，或换一个库名 `--db <新库名>`。
- 结束时打印实际表数与菜单数，可对照下表确认导入完整：

| 导入范围 | 表数 | 其中 `ACT_*` | `sys_menu` 条数 |
| -------- | ---: | ---: | ---: |
| 默认 3 个脚本 | 82 | 39 | 107 |
| `--with-demo` | 86 | 39 | 127 |
| `--with-ai` | 87 | 39 | 122 |
| `--with-demo --with-ai` | 91 | 39 | 142 |

> Flowable 引擎表共 45 张：`ACT_*` 39 张 + `FLW_*` 6 张。
>
> 常用参数：`--host --port --user --password --db --with-demo --with-ai --driver-jar --sql-dir`；`java deploy/InitDb.java --help` 查看全部说明。

#### 不想用脚本或拿不到驱动

- **改用方式 B（Docker）**：MySQL 容器首次启动时由 `deploy/seed-sql.sh` 自动以 utf8mb4 播种，不需要本地 JDK 驱动。
- **用 mysql 客户端手工导入**：按 [README](../README.md)「快速开始 → 2. 初始化数据库」的 5 条 `SOURCE` 行顺序执行，务必带 `--default-character-set=utf8mb4`：

```bash
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p \
  -e "CREATE DATABASE IF NOT EXISTS jffast DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p jffast < sql/system_sql.sql
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p jffast < sql/flowable_schema/flowable_mysql_all.sql
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -uroot -p jffast < sql/system_init_data.sql
# 可选：demo_all.sql、ai_knowledge.sql
```

### 3. 编译并启动后端

```bash
mvn clean install -DskipTests
cd jffast-boot
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

日志出现 `Started JfFastApplication` 即启动成功；健康检查：<http://localhost:7200/jffast-api/actuator/health>。

> 按方式 A2 导出的 `MYSQL_*` / `REDIS_*` 只对当前终端生效：请保持在同一终端里执行上面的启动命令，后端才会连到那套已有的 MySQL / Redis。

### 4. 启动前端（可选）

```bash
cd ..
git clone https://github.com/jfspeed/jffast-ui.git ../jffast-ui
cd ../jffast-ui && npm ci && npm run dev
```

打开 <http://localhost:7201>，账号 `admin` / `test1234`（公开测试值，登录后请立即修改）。

- 前端 dev server 把 `/jffast-api` 代理到 `http://localhost:7200`。后端不在本机或端口不同时，在 `jffast-ui` 建 `.env.development.local` 覆盖 `VITE_PROXY_TARGET`（见 jffast-ui 快速开始「连接已有 / 非本机后端」）。
- 登录密码用 RSA 公钥加密，公钥由后端 `GET /jffast-api/sys/rsaPublicKey` 动态下发；dev profile 下密钥对启动时自动生成，本地无需配置。

---

## 方式 B：Docker 一键

```bash
# 后端仓与前端仓并列 clone 后（init.sh 会自动把公钥同步给前端仓）
docker network create jffast-net                        # 两栈共用网络，只需一次
bash deploy/init.sh                                     # 生成 deploy/.env、RSA 密钥对、随机口令
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build
```

MySQL 首启自动播种默认 3 个 SQL 脚本；前端栈启动后访问 <http://localhost:7201/>，账号 `admin`，口令见 `deploy/.env` 的 `JFFAST_INIT_PASSWORD`。端口、数据卷、升级与排错见 [deploy/README.md](../deploy/README.md)。

---

## 默认地址速查

| 服务 | 地址 |
| ---- | ---- |
| 后端 API（context-path） | <http://localhost:7200/jffast-api> |
| 接口文档（Swagger） | <http://localhost:7200/jffast-api/swagger-ui.html> |
| 健康检查 | <http://localhost:7200/jffast-api/actuator/health> |
| 前端页面（dev） | <http://localhost:7201> |
| MySQL / Redis（本地 compose） | `127.0.0.1:3306` / `127.0.0.1:6379` |

---

## 常见问题

1. **`java deploy/InitDb.java` 提示「未找到可用的 MySQL JDBC 驱动」**
   本机没有驱动且下载失败。设置 `JFFAST_MAVEN_REPO=<可访问的 Maven 仓库>` 后重试；或手动把 `mysql-connector-j-*.jar` 放到 `deploy/lib/` / 用 `--driver-jar` 指定；或改走方式 B / mysql 客户端。
2. **脚本提示「数据库已有 N 张表，判定为已初始化」**
   这是防止重复导入的保护，不是故障。换 `--db <新库名>`，或先 `DROP DATABASE jffast` 再重跑。
3. **后端启动报 `Table 'jffast.act_ge_property' doesn't exist`**
   没有导入 Flowable 表。执行 `java deploy/InitDb.java`（或手工导入 `sql/flowable_schema/flowable_mysql_all.sql`）。Flowable 引擎判断 schema 已存在时会忽略当前库：同一 MySQL 实例里任意库有 `ACT_*` 表，引擎就直接走升级分支，所以工作流表必须在**首次启动前**导入。
4. **`Access denied for user 'root'`**
   口令不对。脚本默认口令 `test1234`（对应 `docker compose up -d` 起的容器）；自备 MySQL 请用 `--password` 或环境变量 `MYSQL_PASSWORD`。
5. **登录失败 / 提示解密错误**
   确认后端已启动且 `/jffast-api/sys/rsaPublicKey` 可达。自定义部署时确认前后端 RSA 公私钥是同一对（见 [部署指南](../deploy/README.md)）。
6. **端口被占用（3306 / 6379 / 7200 / 7201）**
   停掉本机已有实例，或用 `--port` / 环境变量把脚本连到别的端口。
7. **需要示例模块或 AI 知识库**
   `java deploy/InitDb.java --with-demo --with-ai`（只对空库生效）。
8. **页面能开但菜单/接口 404**
   后端未启动，或后端 context-path 与前端代理不一致（默认 `/jffast-api`）。

---

## 下一步

- 部署到服务器（单容器 / Compose / Helm / K8s / 排错）：[deploy/README.md](../deploy/README.md)
- 后端开发规范（分层、编码、代码生成器）：[docs/开发规范.md](开发规范.md)
- 工作流：`docs/flowable.md` · 限流：`docs/api-rate-limiting.md` · 演示模式：`docs/demo-mode.md`