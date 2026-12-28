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
package cn.jfspeed.common.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author jffast
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface IgnoreBaseField {
    boolean tenantId() default false;
    boolean deptId() default false;
    boolean createBy() default false;
    boolean createTime() default false;
    boolean updateBy() default false;
    boolean updateTime() default false;
    /**
     * 仅跳过租户自动填充，但不从 SQL 中剔除 tenant_id 列。
     * 用于 tenant_id 由业务服务显式维护、且确实存在该列的表（如 sys_tenant_config）。
     */
    boolean skipTenantAutoFill() default false;
}
