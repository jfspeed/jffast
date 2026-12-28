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
package cn.jfspeed.mybatis.tenant;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 多租户配置属性。
 *
 * <pre>
 * jffast:
 *   mybatis:
 *     tenant:
 *       enabled: true                     # 是否启用多租户隔离
 *       column: tenant_id                 # 租户字段名
 *       ignore-tables: sys_menu,sys_safe  # 忽略租户过滤的表
 *       ignore-urls: []                   # 忽略租户过滤的 URL（Ant 风格，支持 ** 通配）
 *       config-cache-seconds: 60          # 扩展配置读取缓存秒数（无扩展配置时可不改）
 * </pre>
 *
 * @author jffast
 */
@Data
@ConfigurationProperties(prefix = "jffast.mybatis.tenant")
public class TenantProperties {

    /** 是否启用多租户隔离，默认 false（单租户部署保持原有行为） */
    private boolean enabled = false;

    /** 租户字段名，默认 tenant_id */
    private String column = "tenant_id";

    /** 忽略租户过滤的表名列表 */
    private List<String> ignoreTables = new ArrayList<>();

    /** 忽略租户过滤的 URL 列表 */
    private List<String> ignoreUrls = new ArrayList<>();

    /** 扩展配置读取的进程内缓存时长（秒），默认 60；0 表示不缓存 */
    private int configCacheSeconds = 60;
}