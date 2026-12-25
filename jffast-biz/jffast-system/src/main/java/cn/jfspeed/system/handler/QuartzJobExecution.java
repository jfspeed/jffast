/*
 * Copyright 2024-2026 jffast
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.jfspeed.system.handler;

import cn.jfspeed.job.handler.DefaultQuartzJob;

/**
 * 任务执行体（**兼容别名**）。
 *
 * <p>实际执行逻辑位于 `jffast-starter-job` 的 {@link DefaultQuartzJob}
 * （带 Redis 分布式锁 + 自带 `sys_job_log` 落库 + 归属服务语义）。
 *
 * <p><b>为什么必须保留本类</b>：单体形态使用 Quartz **JDBC jobstore**
 * （`QRTZ_*` 表，见 `jffast-boot/application.yml` 的 `job-store-type: jdbc`），
 * 触发器会把**执行类的全限定名持久化在数据库里**。若删除本类，调度器执行
 * `rescheduleJob` 或删除这些触发器时需要加载该类，可能抛出
 * `JobPersistenceException: Couldn't remove trigger:
 * cn.jfspeed.system.handler.QuartzJobExecution [Caused by: ClassNotFoundException]`，
 * 表现为任务无法修改 cron 或执行；该风险仅存在于含存量 QRTZ_ 数据的部署。
 *
 * <p>本类是无额外逻辑的兼容别名，行为继承 {@link DefaultQuartzJob}：
 * 存量触发器可以继续加载，并获得加锁、日志落库到 starter 侧等当前实现能力。
 *
 * @author jffast
 * @deprecated 新代码请直接使用 {@code cn.jfspeed.job.handler.DefaultQuartzJob}；
 *             本类仅为兼容存量 JDBC jobstore 中持久化的触发器而保留，不要在其中添加逻辑。
 */
@Deprecated(since = "2026-09-23")
public class QuartzJobExecution extends DefaultQuartzJob {
}
