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

import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.NullValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 租户行级过滤处理器单元测试。
 *
 * @author jffast
 */
class TenantLineHandlerTest {

    private TenantRuleProvider provider;
    private TenantTableColumnResolver resolver;
    private JfFastTenantLineHandler handler;

    @BeforeEach
    void setUp() {
        provider = mock(TenantRuleProvider.class);
        resolver = mock(TenantTableColumnResolver.class);
        when(provider.isEnabled()).thenReturn(true);
        when(provider.getColumn()).thenReturn("tenant_id");
        when(provider.getIgnoreTables()).thenReturn(Set.of("sys_extra_config"));
        when(provider.internalIgnoreTables()).thenReturn(Set.of("sys_internal_config"));
        when(resolver.hasColumn("biz_order", "tenant_id")).thenReturn(true);
        when(resolver.hasColumn("biz_no_tenant", "tenant_id")).thenReturn(false);
        handler = new JfFastTenantLineHandler(provider, resolver);
        TenantContext.setTenantId(5L);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("平台默认忽略表与扩展内部表不追加租户条件")
    void defaultAndInternalIgnoreTables() {
        assertTrue(handler.ignoreTable("sys_menu"));
        assertTrue(handler.ignoreTable("sys_tenant"));
        assertTrue(handler.ignoreTable("sys_notification_template_group"));
        assertTrue(handler.ignoreTable("sys_internal_config"));
    }

    @Test
    @DisplayName("无租户上下文或开关关闭时放行")
    void passThroughWhenNoContextOrDisabled() {
        TenantContext.clear();
        assertTrue(handler.ignoreTable("biz_order"));

        TenantContext.setTenantId(5L);
        when(provider.isEnabled()).thenReturn(false);
        assertTrue(handler.ignoreTable("biz_order"));
    }

    @Test
    @DisplayName("规则忽略表与无租户列的表跳过，正常业务表追加条件")
    void scopeByTable() {
        assertTrue(handler.ignoreTable("sys_extra_config"));
        assertTrue(handler.ignoreTable("biz_no_tenant"));
        assertFalse(handler.ignoreTable("biz_order"));
    }

    @Test
    @DisplayName("条件值取当前租户，缺上下文时为空值")
    void tenantExpression() {
        assertInstanceOf(LongValue.class, handler.getTenantId());
        assertEquals(5L, ((LongValue) handler.getTenantId()).getValue());
        assertEquals("tenant_id", handler.getTenantIdColumn());

        TenantContext.clear();
        assertInstanceOf(NullValue.class, handler.getTenantId());
    }
}