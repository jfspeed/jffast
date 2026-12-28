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

/**
 * 租户上下文：基于普通 {@link ThreadLocal}，值不随线程池复用自动传递。
 *
 * <p><b>异步/定时/消息约定</b>：普通 ThreadLocal 不随线程切换传递，后台线程必须在提交侧
 * 捕获租户并在执行侧通过 {@code TenantScopeBridge} 恢复，finally 中清理，否则租户拦截器
 * 在无上下文时放行，等于静默全量视角。
 *
 * @author jffast
 */
public final class TenantContext {

    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_ID.get();
    }

    public static void clear() {
        TENANT_ID.remove();
    }
}