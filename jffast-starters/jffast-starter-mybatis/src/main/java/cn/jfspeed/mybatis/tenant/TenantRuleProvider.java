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

import java.util.Set;

/**
 * 租户规则提供者：运行时读取租户开关、列名、忽略表/URL 的统一出口。
 *
 * <p>默认实现直接读取 {@link TenantProperties}；需要数据库级动态配置时，可声明自定义
 * 实现并标记为 {@code @Primary}，覆盖默认规则。实现必须保证：
 * <ul>
 *   <li>{@link #internalIgnoreTables()} 不访问数据库，供拦截器在读取任何动态配置前斩断递归；</li>
 *   <li>读取异常时自行降级为安全默认值，不向上抛出。</li>
 * </ul>
 *
 * @author jffast
 */
public interface TenantRuleProvider {

    /** 是否启用租户隔离 */
    boolean isEnabled();

    /** 租户列名 */
    String getColumn();

    /** 忽略租户过滤的表名（不含内部固定忽略表） */
    Set<String> getIgnoreTables();

    /** 忽略租户过滤的 URL 模式 */
    Set<String> getIgnoreUrls();

    /**
     * 读取动态配置前就必须忽略的内部表（实现不得访问数据库，避免递归查询）。
     */
    default Set<String> internalIgnoreTables() {
        return Set.of();
    }
}